package com.ehub.config;

import io.minio.MinioClient;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.http.Method;
import org.junit.jupiter.api.Test;
import java.net.URI;
import static org.junit.jupiter.api.Assertions.*;

class PlaybackClientTest {
    @Test void signsPublicHostWithoutConnectingToIt() throws Exception {
        var properties = new MinioProperties("http://minio:9000","test-user","test-password","test-media");
        var storage = MinioClient.builder().endpoint(properties.endpoint()).build();
        assertSame(storage, new PlaybackClient(storage,properties,"").client());
        var client = new PlaybackClient(storage,properties,"https://media.example.test").client();
        var url = URI.create(client.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Method.GET).bucket(properties.bucket()).object("courses/a b/video.mp4").expiry(300).build()));
        assertEquals("https",url.getScheme());
        assertEquals("media.example.test",url.getHost());
        assertEquals("/test-media/courses/a b/video.mp4",url.getPath());
        assertTrue(url.getQuery().contains("X-Amz-Signature="));
    }
}
