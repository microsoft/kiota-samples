package kiotaposts;

import com.microsoft.kiota.RequestAdapter;
import com.microsoft.kiota.RequestInformation;
import com.microsoft.kiota.serialization.SerializationWriter;
import com.microsoft.kiota.serialization.SerializationWriterFactory;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AppTest {

    static RequestAdapter createStubAdapter(
            final List<String> recordedRequests,
            final List<?> collectionResult,
            final Object singleResult) {
        final SerializationWriter writer =
                (SerializationWriter)
                        Proxy.newProxyInstance(
                                SerializationWriter.class.getClassLoader(),
                                new Class<?>[] {SerializationWriter.class},
                                (proxy, method, args) -> {
                                    if ("getSerializedContent".equals(method.getName())) {
                                        return new ByteArrayInputStream(new byte[0]);
                                    }
                                    return null;
                                });
        final SerializationWriterFactory writerFactory =
                (SerializationWriterFactory)
                        Proxy.newProxyInstance(
                                SerializationWriterFactory.class.getClassLoader(),
                                new Class<?>[] {SerializationWriterFactory.class},
                                (proxy, method, args) -> {
                                    if ("getSerializationWriter".equals(method.getName())) {
                                        return writer;
                                    }
                                    return null;
                                });
        return (RequestAdapter)
                Proxy.newProxyInstance(
                        RequestAdapter.class.getClassLoader(),
                        new Class<?>[] {RequestAdapter.class},
                        (proxy, method, args) -> {
                            final String name = method.getName();
                            if ("getSerializationWriterFactory".equals(name)) {
                                return writerFactory;
                            }
                            if ("getBaseUrl".equals(name)) {
                                return "https://jsonplaceholder.typicode.com";
                            }
                            if (args != null && args.length > 0 && args[0] instanceof RequestInformation) {
                                final RequestInformation info = (RequestInformation) args[0];
                                recordedRequests.add(info.httpMethod + " " + info.urlTemplate);
                            }
                            if ("sendCollection".equals(name)) {
                                return collectionResult;
                            }
                            if ("send".equals(name)) {
                                return singleResult;
                            }
                            return null;
                        });
    }

    @Test
    public void postsClientHandlesNullApiResponsesWithoutThrowing() {
        final List<String> recordedRequests = new ArrayList<>();
        final RequestAdapter adapter = createStubAdapter(recordedRequests, null, null);
        final kiotaposts.client.PostsClient client = new kiotaposts.client.PostsClient(adapter);

        assertNull(client.posts().get());
        assertNull(client.posts().byPostId(5).get());
        assertNull(client.posts().post(new kiotaposts.client.models.Post()));
        assertNull(client.posts().byPostId(5).patch(new kiotaposts.client.models.Post()));
        client.posts().byPostId(5).delete();

        assertEquals(5, recordedRequests.size());
    }

    @Test
    public void postsClientExecutesFullCrudWorkflowWithPopulatedResponses() {
        final List<String> recordedRequests = new ArrayList<>();
        final kiotaposts.client.models.Post post = new kiotaposts.client.models.Post();
        post.setId(5);
        post.setTitle("Sample");
        post.setBody("Body");

        final List<kiotaposts.client.models.Post> posts = new ArrayList<>();
        posts.add(post);

        final RequestAdapter adapter = createStubAdapter(recordedRequests, posts, post);
        final kiotaposts.client.PostsClient client = new kiotaposts.client.PostsClient(adapter);

        assertEquals(1, client.posts().get().size());
        assertEquals(Integer.valueOf(5), client.posts().byPostId(5).get().getId());
        assertEquals(Integer.valueOf(5), client.posts().post(post).getId());
        assertEquals(Integer.valueOf(5), client.posts().byPostId(5).patch(post).getId());
        client.posts().byPostId(5).delete();

        assertEquals(5, recordedRequests.size());
        assertTrue(recordedRequests.get(0).startsWith("GET ") && recordedRequests.get(0).contains("/posts"));
        assertTrue(recordedRequests.get(1).startsWith("GET ") && recordedRequests.get(1).contains("/posts/{post%2Did}"));
        assertTrue(recordedRequests.get(2).startsWith("POST ") && recordedRequests.get(2).contains("/posts"));
        assertTrue(recordedRequests.get(3).startsWith("PATCH ") && recordedRequests.get(3).contains("/posts/{post%2Did}"));
        assertTrue(recordedRequests.get(4).startsWith("DELETE ") && recordedRequests.get(4).contains("/posts/{post%2Did}"));
    }
}
