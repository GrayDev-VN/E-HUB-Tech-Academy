CREATE TABLE course_attachments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    course_id UUID NOT NULL REFERENCES courses (id),
    object_key TEXT NOT NULL,
    original_name TEXT NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    size_bytes BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_course_attachments_object_key UNIQUE (object_key),
    CONSTRAINT ck_course_attachments_size_positive CHECK (size_bytes > 0)
);

CREATE INDEX idx_course_attachments_course_id ON course_attachments (course_id);
