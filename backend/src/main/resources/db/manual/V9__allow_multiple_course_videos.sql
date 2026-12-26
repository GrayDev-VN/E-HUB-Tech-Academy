ALTER TABLE course_videos
    DROP CONSTRAINT IF EXISTS ck_course_videos_main_only;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'course_videos'::regclass
          AND conname = 'ck_course_videos_position'
    ) THEN
        ALTER TABLE course_videos
            ADD CONSTRAINT ck_course_videos_position CHECK (position >= 0);
    END IF;
END;
$$;
