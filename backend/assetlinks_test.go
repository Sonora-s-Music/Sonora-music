package main

import (
	"encoding/json"
	"net/http"
	"strings"
	"testing"

	"github.com/KabirSinghBhatia/BitChord/backend/config"
)

func TestAndroidAssetLinks(t *testing.T) {
	previous := config.AndroidCertificateFingerprints
	t.Cleanup(func() { config.AndroidCertificateFingerprints = previous })

	server := setupTestServer()
	defer server.Close()
	endpoint := server.URL + "/.well-known/assetlinks.json"
	fingerprint := strings.Repeat("ab:", 31) + "ab"
	config.AndroidCertificateFingerprints = []string{"invalid", fingerprint}

	response, err := http.Get(endpoint)
	if err != nil {
		t.Fatal(err)
	}
	defer response.Body.Close()
	if response.StatusCode != http.StatusOK || response.Header.Get("Content-Type") != "application/json" {
		t.Fatalf("expected 200 application/json, got %d %q", response.StatusCode, response.Header.Get("Content-Type"))
	}
	var statements []androidAssetStatement
	if err := json.NewDecoder(response.Body).Decode(&statements); err != nil {
		t.Fatal(err)
	}
	if len(statements) != 1 {
		t.Fatalf("expected one statement, got %v", statements)
	}
	statement := statements[0]
	if statement.Target.Namespace != "android_app" || statement.Target.PackageName != "moe.susil.sonora" ||
		len(statement.Relation) != 1 || statement.Relation[0] != "delegate_permission/common.handle_all_urls" ||
		len(statement.Target.Fingerprints) != 1 || statement.Target.Fingerprints[0] != strings.ToUpper(fingerprint) {
		t.Fatalf("unexpected Android app association: %+v", statement)
	}

	config.AndroidCertificateFingerprints = nil
	missing, err := http.Get(endpoint)
	if err != nil {
		t.Fatal(err)
	}
	defer missing.Body.Close()
	if missing.StatusCode != http.StatusNotFound {
		t.Fatalf("expected 404 without a signing fingerprint, got %d", missing.StatusCode)
	}
}
