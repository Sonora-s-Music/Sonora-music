package main

import (
	"encoding/json"
	"net/http"
	"net/http/httptest"
	"slices"
	"strings"
	"testing"
)

func TestAndroidAppLinksReturnsProductionAssociation(t *testing.T) {
	first := strings.Repeat("A1:", 31) + "A1"
	second := strings.Repeat("B2:", 31) + "B2"
	w := httptest.NewRecorder()
	r := httptest.NewRequest(http.MethodGet, "/.well-known/assetlinks.json", nil)
	androidAppLinks("invalid, "+strings.ToLower(first)+", "+second)(w, r)

	if w.Code != http.StatusOK || w.Header().Get("Content-Type") != "application/json" {
		t.Fatalf("got status %d and content type %q", w.Code, w.Header().Get("Content-Type"))
	}
	var statements []appLinkStatement
	if err := json.Unmarshal(w.Body.Bytes(), &statements); err != nil {
		t.Fatal(err)
	}
	if len(statements) != 1 {
		t.Fatalf("got %d statements, want 1", len(statements))
	}
	statement := statements[0]
	if !slices.Equal(statement.Relation, []string{"delegate_permission/common.handle_all_urls"}) ||
		statement.Target.Namespace != "android_app" || statement.Target.PackageName != "moe.susil.sonora" ||
		!slices.Equal(statement.Target.Fingerprints, []string{first, second}) {
		t.Fatalf("unexpected association: %+v", statement)
	}
}

func TestAndroidAppLinksRequiresValidFingerprint(t *testing.T) {
	w := httptest.NewRecorder()
	r := httptest.NewRequest(http.MethodGet, "/.well-known/assetlinks.json", nil)
	androidAppLinks("not-a-fingerprint")(w, r)
	if w.Code != http.StatusNotFound {
		t.Fatalf("got status %d, want 404", w.Code)
	}
}

func TestSonoraHostUsesProductionFingerprint(t *testing.T) {
	w := httptest.NewRecorder()
	r := httptest.NewRequest(http.MethodGet, "https://sonora-listen-together.onrender.com/.well-known/assetlinks.json", nil)
	androidAppLinks("")(w, r)
	if w.Code != http.StatusOK || !strings.Contains(w.Body.String(), sonoraReleaseFingerprint) {
		t.Fatalf("expected Sonora release association, got status %d and body %s", w.Code, w.Body)
	}
}
