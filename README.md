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

