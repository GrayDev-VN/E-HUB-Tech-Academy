INSERT INTO forum_topics (name, slug) VALUES
    ('Java & Spring Boot', 'java-spring-boot'),
    ('Frontend Engineering', 'frontend-engineering'),
    ('Database & SQL', 'database-sql'),
    ('Cloud & DevOps', 'cloud-devops'),
    ('Định hướng nghề nghiệp', 'career')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO tags (name, slug) VALUES
    ('Java', 'java'),
    ('Spring Boot', 'spring-boot'),
    ('React', 'react'),
    ('PostgreSQL', 'postgresql'),
    ('Docker', 'docker'),
    ('MinIO', 'minio'),
    ('API', 'api'),
    ('Security', 'security')
ON CONFLICT (slug) DO NOTHING;
