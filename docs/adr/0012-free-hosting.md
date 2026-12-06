# ADR-0012: Free hosting: Cloudflare Pages + Render + Neon

- **Status:** Accepted
- **Date:** 2026-12-05

## Context
No budget (NFR-COST-01). Options compared in December 2026: Render free web service (512 MB, sleeps after ~15 min idle, cold start 30–60 s for Spring Boot), Koyeb free (similar, card required), Oracle Cloud Always Free VM (no sleep, but complex console, card required, allowances reduced in 2026), Neon free Postgres (~1 GB per project, scales to zero), static hosting on Cloudflare Pages/Netlify/GitHub Pages.

## Decision
Frontend on **Cloudflare Pages**, backend as Docker image on **Render free**, database on **Neon free**. Accounts registered on the school e-mail. Plan B: Oracle Always Free VM or ~5 USD/month VPS with docker compose.

## Consequences
0 per month. Accepted downside: first request after idle waits up to a minute (frontend shows a hint). Free tiers change without notice — re-check yearly; everything is Docker + standard Postgres, so moving takes about an hour.
