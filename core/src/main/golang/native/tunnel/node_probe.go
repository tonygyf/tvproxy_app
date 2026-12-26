package tunnel

import (
	"context"
	"errors"
	"io"
	"net"
	"time"

	"github.com/metacubex/http"
	"github.com/metacubex/mihomo/adapter/outboundgroup"
	"github.com/metacubex/mihomo/component/ca"
	C "github.com/metacubex/mihomo/constant"
	"github.com/metacubex/mihomo/tunnel"
)

const probeDownloadLimit = 8 * 1024 * 1024

func ProbeNode(ctx context.Context, group, name, target string, speed bool) float64 {
	proxy := tunnel.Proxies()[group]
	if proxy == nil {
		return -1
	}
	selector, ok := proxy.Adapter().(outboundgroup.ProxyGroup)
	if !ok {
		return -1
	}
	for _, node := range selector.Proxies() {
		if node.Name() != name {
			continue
		}
		switch node.Type() {
		case C.Direct, C.Reject, C.RejectDrop, C.Compatible, C.Pass, C.PassRule, C.Rematch, C.Dns:
			return -1
		}
		result, err := measureNode(ctx, node.DialContext, target, speed)
		if err == nil {
			return result
		}
		if errors.Is(ctx.Err(), context.DeadlineExceeded) {
			return -2
		}
		return -1
	}
	return -1
}

func measureNode(
	ctx context.Context,
	dial func(context.Context, *C.Metadata) (C.Conn, error),
	target string,
	speed bool,
) (float64, error) {
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, target, nil)
	if err != nil {
		return 0, err
	}
	req.Header.Set("Cache-Control", "no-cache")
	tls, err := ca.GetTLSConfig(ca.Option{})
	if err != nil {
		return 0, err
	}
	// Supplying the outbound dialer bypasses both the system proxy and the profile's active choice.
	transport := &http.Transport{
		TLSClientConfig:    tls,
		DisableKeepAlives:  true,
		DisableCompression: true,
		DialContext: func(ctx context.Context, _, address string) (net.Conn, error) {
			metadata := C.Metadata{NetWork: C.TCP}
			if err := metadata.SetRemoteAddress(address); err != nil {
				return nil, err
			}
			return dial(ctx, &metadata)
		},
	}
	client := &http.Client{
		Transport: transport,
		CheckRedirect: func(*http.Request, []*http.Request) error {
			return http.ErrUseLastResponse
		},
	}
	start := time.Now()
	response, err := client.Do(req)
	if err != nil {
		return 0, err
	}
	defer response.Body.Close()
	if !speed && response.StatusCode == http.StatusNoContent {
		elapsed := time.Since(start).Milliseconds()
		if elapsed < 1 {
			elapsed = 1
		}
		return float64(elapsed), nil
	}
	if !speed || (response.StatusCode != http.StatusOK && response.StatusCode != http.StatusPartialContent) {
		return 0, errors.New("unexpected probe response")
	}

	bodyStart := time.Now()
	n, err := io.Copy(io.Discard, io.LimitReader(response.Body, probeDownloadLimit))
	// A timed sample still measures throughput when the node delivered data.
	if err != nil && !errors.Is(ctx.Err(), context.DeadlineExceeded) {
		return 0, err
	}
	if n == 0 {
		return 0, errors.New("empty download sample")
	}
	return float64(n) * 8 / time.Since(bodyStart).Seconds() / 1_000_000, nil
}
