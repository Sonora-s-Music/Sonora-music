package hub

import (
	"net/http"
	"net/http/httptest"
	"runtime"
	"strings"
	"testing"
	"time"

	"github.com/gorilla/websocket"
)

// A blocked listener must not back up broadcasts for other rooms.
func TestSlowClientDoesNotDelayOtherParties(t *testing.T) {
	upgrader := websocket.Upgrader{CheckOrigin: func(*http.Request) bool { return true }}
	serverConns := make(chan *websocket.Conn, 4)
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		conn, err := upgrader.Upgrade(w, r, nil)
		if err != nil {
			return
		}
		serverConns <- conn
		<-r.Context().Done()
	}))
	defer srv.Close()

	url := "ws" + strings.TrimPrefix(srv.URL, "http")
	dial := func() *websocket.Conn {
		c, _, err := websocket.DefaultDialer.Dial(url, nil)
		if err != nil {
			t.Fatalf("dial: %v", err)
		}
		return c
	}

	// The slow client: it completes the handshake and then never reads again, so
	// its socket buffers fill and server writes stall.
	slowClient := dial()
	defer slowClient.Close()
	slowServer := <-serverConns

	// A healthy client in a different party, drained continuously.
	fastClient := dial()
	defer fastClient.Close()
	fastServer := <-serverConns
	received := make(chan time.Time, 16)
	go func() {
		for {
			if _, _, err := fastClient.ReadMessage(); err != nil {
				return
			}
			select {
			case received <- time.Now():
			default:
			}
		}
	}()

	h := NewHub()
	defer h.Attach("AAAAAA", "slow", slowServer).Close()
	defer h.Attach("BBBBBB", "fast", fastServer).Close()

	big := strings.Repeat("x", 8<<20)
	before := runtime.NumGoroutine()
	slowDone := make(chan time.Duration, 1)
	go func() {
		start := time.Now()
		h.Broadcast("AAAAAA", big, "")
		slowDone <- time.Since(start)
	}()

	// Give the slow write time to actually block on a full socket buffer.
	time.Sleep(200 * time.Millisecond)

	start := time.Now()
	h.Broadcast("BBBBBB", "heartbeat", "")
	otherParty := time.Since(start)

	slowTook := <-slowDone
	after := runtime.NumGoroutine()

	t.Logf("slow-client broadcast: %v", slowTook)
	t.Logf("unrelated party broadcast while it was blocked: %v", otherParty)
	t.Logf("goroutines before=%d after=%d", before, after)

	if otherParty > 500*time.Millisecond {
		t.Errorf("a blocked client delayed an unrelated party by %v", otherParty)
	}
	if slowTook >= time.Second {
		t.Errorf("broadcast waited for a blocked listener: %v", slowTook)
	}
	if after > before+4 {
		t.Errorf("goroutines grew from %d to %d around one broadcast", before, after)
	}
}

// A blocked member must not delay either the current or the next room frame.
func TestSlowClientDoesNotStopItsOwnParty(t *testing.T) {
	upgrader := websocket.Upgrader{CheckOrigin: func(*http.Request) bool { return true }}
	serverConns := make(chan *websocket.Conn, 4)
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		conn, err := upgrader.Upgrade(w, r, nil)
		if err != nil {
			return
		}
		serverConns <- conn
		<-r.Context().Done()
	}))
	defer srv.Close()

	url := "ws" + strings.TrimPrefix(srv.URL, "http")
	slowClient, _, err := websocket.DefaultDialer.Dial(url, nil)
	if err != nil {
		t.Fatalf("dial slow: %v", err)
	}
	defer slowClient.Close()
	slowServer := <-serverConns

	fastClient, _, err := websocket.DefaultDialer.Dial(url, nil)
	if err != nil {
		t.Fatalf("dial fast: %v", err)
	}
	defer fastClient.Close()
	fastServer := <-serverConns

	h := NewHub()
	defer h.Attach("AAAAAA", "slow", slowServer).Close()
	defer h.Attach("AAAAAA", "fast", fastServer).Close()

	got := make(chan time.Time, 8)
	go func() {
		for {
			if _, _, err := fastClient.ReadMessage(); err != nil {
				return
			}
			got <- time.Now()
		}
	}()

	big := strings.Repeat("y", 8<<20)
	go func() {
		h.Broadcast("AAAAAA", big, "")
		h.Broadcast("AAAAAA", "next playback update", "")
	}()

	select {
	case at := <-got:
		t.Logf("the healthy member of the same party was written to at %v", at.Format("15:04:05.000"))
	case <-time.After(2 * time.Second):
		t.Fatal("a blocked member stopped its own party from being written to")
	}
	select {
	case <-got:
	case <-time.After(2 * time.Second):
		t.Fatal("a blocked member delayed a later broadcast")
	}
}
