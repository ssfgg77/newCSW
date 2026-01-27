# project
A loca user-agent application lets local users register/login, 
connect their own Schwab account via Schwab OAuth2 Authorization flow, 
give authorrization to user-agen to access user protected account
view account data, and place trades 


#repo root
root folder is C:\myproject\codex5.2\new_oauth, do NOT look  or work beyond root folder.

#project requirements

1. The project Must have polish web UI for end user

#dev run note
- Start the backend from the `backend/` directory so `file:../web/` resolves to `<repo-root>/web/`.
- Use the `dev` profile to enable static UI serving from `../web/`.

#logging and secrets
- Do not log OAuth codes, access/refresh tokens, client secrets, or full OAuth URLs with query strings.
- When adding logs, scrub query strings and Authorization headers.

#runbook
##required env vars
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SCHWAB_OAUTH_AUTHORIZE_URL`
- `SCHWAB_OAUTH_TOKEN_URL`
- `SCHWAB_OAUTH_REDIRECT_URI`
- `SCHWAB_OAUTH_CLIENT_ID`
- `SCHWAB_OAUTH_CLIENT_SECRET`
- `SCHWAB_API_BASE_URL`

##optional env vars
- `SCHWAB_OAUTH_SCOPES`
- `SCHWAB_OAUTH_STATE_TTL_SECONDS`

##https and callback
- The callback in `SCHWAB_OAUTH_REDIRECT_URI` must be HTTPS and must match the Schwab app registration.
- For local development, use an HTTPS tunnel or local TLS termination and update the callback URL accordingly.

##run location
- Start the backend from the `backend/` directory and use the `dev` profile for static UI serving.

