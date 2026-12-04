# EH-009: Community schema, DTO and mapper handoff

## Scope

Week 1 foundation: CourseComment, Topic, Tag, ForumPost, ForumReply and
ForumPostTag. The composite key is ForumPostTagId. Includes request/response
DTOs, CommunityMapper and the initial CourseCommentRepository.

CourseComment HTTP APIs belong to EH-010. Forum CRUD belongs to week 2.
This handoff does not claim JWT, HTTP permissions or UI integration are tested.

## Schema

| Entity | Table | Key relationships |
|---|---|---|
| CourseComment | course_comments | course_id, author_id; parent_id must reference a comment in the same course |
| Topic | forum_topics | unique slug |
| Tag | tags | unique slug |
| ForumPost | forum_posts | topic_id, author_id |
| ForumReply | forum_replies | post_id, author_id; parent_id must reference a reply in the same post |
| ForumPostTag | forum_post_tags | composite primary key (post_id, tag_id) |

V6 is the existing Community migration. Proposed V8 adds parent_id and related
constraints to forum_replies. V1-V7 have not been rewritten for this task.
The V8 number must be checked against the team's migration registry before
integration. A local successful migration does not reserve that number.

The self-parent checks reject parent_id = id. Composite foreign keys enforce
same course/post. These constraints alone do not prevent longer cycles or a
second nesting level; create/update business logic must enforce depth <= 1.

## Access contract for API implementation

| Operation | Required access |
|---|---|
| List course comment roots / replies | Public; course must exist; exclude deleted content and replies under a deleted root |
| Create course comment / reply | LEARNER ACTIVE with Enrollment ACTIVE (FREE or PURCHASE); author from verified principal |
| Edit / soft-delete course comment | Same learner/enrollment requirements, and the actor must be the author |
| Forum writes in week 2 | Authenticated ACTIVE user, with author ownership for editing/deleting |

An administrator does not override author ownership for CourseComment in the
week 1 contract. CourseComment does not require lessonId or moderation fields.
Report and moderation workflows are outside this foundation.

## CourseComment DTO contract

CreateCommentRequest: content (trimmed, 1-2000 characters), optional parentId.
UpdateCommentRequest: content (trimmed, 1-2000 characters). Author/course are
not client-editable fields. Root and reply lists are fetched separately using
page/size; responses do not embed an unlimited reply tree.

CommentResponse fields: id, courseId, author, parentId, content, createdAt,
updatedAt. AuthorSummaryResponse exposes id, displayName and avatarUrl.
The shared ApiResponse wraps endpoint results; do not introduce a second one.
Pagination wrapping is integrated with the shared PageData in EH-010.

Illustrative request payloads (not live API evidence):

```json
{"content":"Root comment","parentId":null}
```

```json
{"content":"First-level reply","parentId":"33333333-3333-4333-8333-333333333333"}
```

Illustrative CommentResponse payloads:

```json
{
  "id":"33333333-3333-4333-8333-333333333333",
  "courseId":"11111111-1111-4111-8111-111111111111",
  "author":{"id":"22222222-2222-4222-8222-222222222222","displayName":"Bao","avatarUrl":null},
  "parentId":null,
  "content":"Root comment",
  "createdAt":"2026-12-04T00:00:00Z",
  "updatedAt":"2026-12-04T00:00:00Z"
}
```

```json
{
  "id":"44444444-4444-4444-8444-444444444444",
  "courseId":"11111111-1111-4111-8111-111111111111",
  "author":{"id":"22222222-2222-4222-8222-222222222222","displayName":"Bao","avatarUrl":null},
  "parentId":"33333333-3333-4333-8333-333333333333",
  "content":"First-level reply",
  "createdAt":"2026-12-04T00:01:00Z",
  "updatedAt":"2026-12-04T00:01:00Z"
}
```

Forum DTOs are prepared for week 2. ReplyResponse also preserves parentId.
ForumPostTagResponse exposes postId/tagId. These prepared DTOs do not imply
that Forum endpoints are implemented in EH-009.

## Validation evidence

Observed on Bao's Windows machine on 2026-12-04:

- compileJava: successful.
- PostgreSQL 16.16 on Docker, host port 15432: backend connected.
- Flyway: successfully applied 8 migrations, database version v8.
- Startup using ddl-auto=validate: initialized EntityManagerFactory and started
  BackendApplication on port 8080.
- Manual SQL checks: 9/9 passed; fixtures rolled back. Covered valid root/reply,
  cross-course parent, cross-post parent, self-parent, duplicate post-tag,
  duplicate topic slug and duplicate tag slug.

Passed on 2026-12-04: six DTO validation and parent-mapping checks in
CommunityContractTest. These are plain unit tests and do not access a database:

```powershell
cd D:\DO_AN_WEB\E-HUB-Bao-Week1\backend
.\gradlew.bat test --tests "com.ehub.community.CommunityContractTest"
```

Read the generated report at build/reports/tests/test/index.html, and update this
evidence section with the actual result before claiming those tests passed.
These checks do not cover JPA save callbacks, repository query execution,
all Forum DTO validations, serialized JSON, HTTP status codes or JWT integration.

## Local runtime configuration

Windows PostgreSQL also listens on 5432. Docker's local PostgreSQL port is
15432 via POSTGRES_PORT in the local .env. The team-selected MinIO server image
is alpine/minio:RELEASE.2025-10-15T17-29-55Z; minio-init uses
cgr.dev/chainguard/minio-client:latest-dev. Keep infrastructure changes distinct
from EH-009 when preparing the PR. Do not commit .env or local credentials.
