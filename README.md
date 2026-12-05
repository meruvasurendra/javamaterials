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

## Course modules

The homepage course catalog lives in `public/index.html`. Each course has its own page in `public/courses/<course>/index.html`. Edit the page for the technology you are working on. Each page contains its own lesson content and topic sidebar. Most modules also have a separate `deep-dive.html` with implementation and design cases. Keep a lesson’s `id` and its sidebar link in sync.

| Module | Path within `public/courses/` |
| --- | --- |
| Core Java and Java releases | `core-java/`, `java-8/`, `java-17/`, `java-21/` |
| Spring and Spring Boot | `spring/` |
| Microservices and system design | `microservices/`, `system-design/` |
| Messaging | `kafka/`, `rabbitmq/` |
| Databases and persistence | `sql/`, `nosql/`, `hibernate/`, `mongodb/` |
| ReactJS | `reactjs/` |
| Full-stack preparation | `full-stack-preparation/` |
| Spring AI 2.1.0 | `spring-ai/` |
| Data structures and LeetCode | `data-structures/` |

Shared styling, lesson search behavior, sidebar highlighting and copy buttons live in `public/assets/`. Illustrated release and preparation lessons use `public/assets/release-lessons.css`. When adding, renaming or moving a lesson, update its sidebar entry and the corresponding search entry in the homepage. Keep shared assets free of course-specific lesson content. The legacy `public/dsa.html` link forwards to the data structures course.

Code blocks are teaching examples. Unless a block includes the surrounding application, add the usual imports, dependencies and application context before running it.

## Spring AI lab

The runnable order-support examples are in [spring-ai-lab/](spring-ai-lab/). The module is independent of the static site build.

## Core Java labs

Run the six [concurrency labs](core-java-lab/) with JDK 21. The website course keeps the study chapters and older examples in `public/courses/core-java/`.
