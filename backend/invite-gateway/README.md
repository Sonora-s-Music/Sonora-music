# Listen Together invite gateway

Deploy this directory as the Vercel project's Root Directory using the Other framework preset. If the project already serves other pages, merge the invite redirect and the public Digital Asset Links file into that project's existing configuration. The Vercel invite is an Android App Link. Visitors whose devices open it in a browser are sent to the Render invite page for the same room.

`/.well-known/assetlinks.json` must be publicly reachable over HTTPS with a 200 response, JSON content type, and the certificate fingerprint of the installed app. The included file lists Sonora's release certificate. A fork or development APK with a different package ID or signing key needs its own Digital Asset Links statement. Install an app version whose manifest registers the Vercel host.

For a second room server, deploy the Go backend from `backend/` to a host that supports persistent WebSocket connections. Set `LISTEN_TOGETHER_SECONDARY_SERVER` in the app build environment or `local.properties` to that origin. Sonora checks both configured room servers in parallel and creates the room on the first healthy one. Keep each room's invite tied to its hosting server. The Vercel invite gateway serves Render rooms.
