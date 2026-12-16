# EH-023 verification — 2026-12-16

Merged develop into the Forum branch and resolved ErrorCode, DiscussionThread, Vite config and frontend README conflicts. Both course comments and Forum behavior are preserved.

Verified in a browser against the real Spring Boot backend and isolated PostgreSQL 16 database, using the existing local mock learner provider:

- Create a tagged post; reload and confirm persistence.
- Edit the post title while preserving its topic and tag.
- Create a root reply and a child reply; edit the child and reload.
- Delete the root; confirm both root and child disappear.
- Soft-delete the post; confirm it disappears from the feed and its detail/reply endpoints return 404.
- Search, topic/tag filtering and pagination verified through real HTTP requests.
- An out-of-range page renders the last valid page; previous-page navigation works.
- Another author's post rejects PATCH and DELETE with 403. Learner taxonomy creation returns 403. Invalid post content and negative page return 400.
- Desktop Forum layout checked visually.

Fixed misleading live/demo labels, new posts/replies incorrectly displaying “edited”, and stale/out-of-range live pagination. Post payloads use the existing trim/deduplication helper.

Validation: 8 relevant Forum/service tests, frontend lint, architecture check, 19 existing screen render cases plus 3 discussion-source cases, and production build pass. The prior backend run passed 33 tests that do not require a database.

Limits: this uses mock local identity, not JWT. The test database uses Hibernate-created entity tables plus the users migration, not a full production migration rehearsal. Shared frontend checks have pre-existing CRLF formatting issues and two courseService tests fail under plain Node because import.meta.env is absent. These unrelated files were not changed.
