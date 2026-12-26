package main

//#include "bridge.h"
import "C"

import (
	"context"
	"sync"
	"sync/atomic"
	"time"

	"cfa/native/tunnel"
)

type nodeProbe struct {
	ctx    context.Context
	cancel context.CancelFunc
}

var nodeProbeID atomic.Uint64
var nodeProbes sync.Map

//export openNodeProbe
func openNodeProbe() C.uint64_t {
	id := nodeProbeID.Add(1)
	ctx, cancel := context.WithCancel(context.Background())
	nodeProbes.Store(id, nodeProbe{ctx, cancel})
	return C.uint64_t(id)
}

//export runNodeProbe
func runNodeProbe(id C.uint64_t, group, node, target C.c_string, speed C.int) C.double {
	probe, ok := nodeProbes.Load(uint64(id))
	if !ok {
		return -1
	}
	timeout := 6 * time.Second
	if speed != 0 {
		timeout = 12 * time.Second
	}
	ctx, cancel := context.WithTimeout(probe.(nodeProbe).ctx, timeout)
	defer cancel()
	return C.double(tunnel.ProbeNode(ctx, C.GoString(group), C.GoString(node), C.GoString(target), speed != 0))
}

//export closeNodeProbe
func closeNodeProbe(id C.uint64_t) {
	if probe, ok := nodeProbes.LoadAndDelete(uint64(id)); ok {
		probe.(nodeProbe).cancel()
	}
}
