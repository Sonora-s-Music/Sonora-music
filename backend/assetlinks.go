package main

import (
	"encoding/json"
	"net/http"
	"regexp"
	"strings"
)

const (
	sonoraInviteHost = "sonora-listen-together.onrender.com"
	// Public signing certificate from the verified production Sonora APK.
	sonoraReleaseFingerprint = "E9:64:14:7E:05:16:E4:7F:6C:3F:88:FF:CD:42:9F:AB:F2:71:67:51:00:3D:FB:34:9E:A9:39:DD:B0:A0:DE:F7"
)

var certificateFingerprintPattern = regexp.MustCompile("^[0-9A-F]{2}(:[0-9A-F]{2}){31}$")

type appLinkTarget struct {
	Namespace    string   `json:"namespace"`
	PackageName  string   `json:"package_name"`
	Fingerprints []string `json:"sha256_cert_fingerprints"`
}

type appLinkStatement struct {
	Relation []string      `json:"relation"`
	Target   appLinkTarget `json:"target"`
}

func androidAppLinks(configuredFingerprints string) http.HandlerFunc {
	var fingerprints []string
	for _, value := range strings.Split(configuredFingerprints, ",") {
		fingerprint := strings.ToUpper(strings.TrimSpace(value))
		if certificateFingerprintPattern.MatchString(fingerprint) {
			fingerprints = append(fingerprints, fingerprint)
		}
	}
	statement := appLinkStatement{
		Relation: []string{"delegate_permission/common.handle_all_urls"},
		Target: appLinkTarget{
			Namespace:    "android_app",
			PackageName:  "moe.susil.sonora",
			Fingerprints: fingerprints,
		},
	}
	return func(w http.ResponseWriter, r *http.Request) {
		association := statement
		if strings.TrimSpace(configuredFingerprints) == "" && strings.EqualFold(r.Host, sonoraInviteHost) {
			association.Target.Fingerprints = []string{sonoraReleaseFingerprint}
		}
		if len(association.Target.Fingerprints) == 0 {
			http.NotFound(w, r)
			return
		}
		w.Header().Set("Content-Type", "application/json")
		_ = json.NewEncoder(w).Encode([]appLinkStatement{association})
	}
}
