# Java Materials

Java and backend engineering lessons with diagrams, examples and interview practice. The site uses static HTML and loads without external libraries.

## Preview locally

Run `python3 -m http.server 8000 --directory public` and open http://localhost:8000.

## Cloudflare Pages with GitHub

1. In Cloudflare, open **Workers & Pages**, create a **Pages** project, and select the Git import option.
2. Select **meruvasurendra/javamaterials** and use the following build settings.

| Setting | Value |
| --- | --- |
| Project name | javamaterials, if available |
| Production branch | main |
| Framework preset | None |
| Root directory | Repository root |
| Build command | Leave blank |
| Build output directory | public |

3. Deploy. Confirm the Pages URL opens the site, then open a lesson and verify its diagram, code and interview answer. Subsequent pushes to `main` update production when automatic production deployments are enabled.

[Cloudflare build configuration](https://developers.cloudflare.com/pages/configuration/build-configuration/) · [Cloudflare Git integration](https://developers.cloudflare.com/pages/configuration/git-integration/)

## Content

All published lessons live in `public/index.html`. Code blocks are teaching examples. Unless a block includes the surrounding application, add the usual imports, dependencies and application context before running it.
