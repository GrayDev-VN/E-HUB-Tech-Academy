ALTER TABLE forum_replies
    ADD COLUMN parent_id UUID;

ALTER TABLE forum_replies
    ADD CONSTRAINT uq_forum_replies_id_post
        UNIQUE (id, post_id);

ALTER TABLE forum_replies
    ADD CONSTRAINT fk_forum_replies_parent_post
        FOREIGN KEY (parent_id, post_id)
            REFERENCES forum_replies (id, post_id);

ALTER TABLE forum_replies
    ADD CONSTRAINT ck_forum_replies_parent_is_other
        CHECK (parent_id <> id);

CREATE INDEX idx_forum_replies_parent_id
    ON forum_replies (parent_id);