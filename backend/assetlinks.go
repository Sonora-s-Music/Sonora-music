package main

import (
	"encoding/json"
	"net/http"
	"regexp"
	"strings"

	"github.com/KabirSinghBhatia/BitChord/backend/config"
)

const sonoraAndroidPackage = "moe.susil.sonora"

var certificateFingerprintPattern = regexp.MustCompile(`^(?:[0-9A-F]{2}:){31}[0-9A-F]{2}$`)

type androidAssetTarget struct {
	Namespace    string   `json:"namespace"`
	PackageName  string   `json:"package_name"`
	Fingerprints []string `json:"sha256_cert_fingerprints"`
}

type androidAssetStatement struct {
	Relation []string           `json:"relation"`
	Target   androidAssetTarget `json:"target"`
}

func handleAndroidAssetLinks(w http.ResponseWriter, r *http.Request) {
	var fingerprints []string
	for _, raw := range config.AndroidCertificateFingerprints {
		fingerprint := strings.ToUpper(raw)
		if certificateFingerprintPattern.MatchString(fingerprint) {
			fingerprints = append(fingerprints, fingerprint)
		}
	}
	if len(fingerprints) == 0 {
		http.NotFound(w, r)
		return
	}

	w.Header().Set("Content-Type", "application/json")
	_ = json.NewEncoder(w).Encode([]androidAssetStatement{{
		Relation: []string{"delegate_permission/common.handle_all_urls"},
		Target: androidAssetTarget{
			Namespace:    "android_app",
			PackageName:  sonoraAndroidPackage,
			Fingerprints: fingerprints,
		},
	}})
}
