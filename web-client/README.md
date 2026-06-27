# HangKai Web Client

React + Vite front end for the HangKai project marketplace and student portal.

## Scripts

- `npm run dev` starts the local Vite dev server on `127.0.0.1:5300`.
- `npm run build` runs TypeScript build checks and produces `dist/`.
- `npm run preview` serves `dist/` on `127.0.0.1:5301` with the local `/api` proxy.
- `npm run check:contract` verifies frontend routes, API endpoints, payment guardrails, and preview proxy expectations.
- `npm run smoke` checks the preview server and backend proxy once local services are running.

## Runtime Notes

The browser uses same-origin `/api` by default. Public catalog data can display local fallback content when the backend is unavailable, but lead submission, account login, order lookup, payment creation, files, and after-sales tickets require the backend service.
