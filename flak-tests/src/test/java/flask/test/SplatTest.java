package flask.test;

import flak.App;
import flak.AppFactory;
import flak.annotations.Route;
import flask.test.util.SimpleClient;
import org.junit.After;
import org.junit.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;

import static org.junit.Assert.assertEquals;

/**
 * The value of a splat, whether the app is hosted at a path or not, and
 * whether the route has a static part or not.
 */
public class SplatTest {

  private App app;

  public static class Handlers {
    @Route("/files/*path")
    public String files(String path) {
      return "files " + path;
    }

    @Route("/user/:id/*path")
    public String user(String id, String path) {
      return "user " + id + " " + path;
    }

    @Route("/*path")
    public String any(String path) {
      return "any " + path;
    }
  }

  @After
  public void tearDown() {
    if (app != null)
      app.stop();
  }

  private SimpleClient start(String path) throws Exception {
    AppFactory factory = TestUtil.getFactory();
    factory.setLocalAddress(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0));
    app = path == null ? factory.createApp() : factory.createApp(path);
    app.scan(new Handlers());
    app.start();
    return new SimpleClient(app.getRootUrl());
  }

  private void check(SimpleClient client) throws Exception {
    assertEquals("files a", client.get("/files/a"));
    assertEquals("files a/b/c", client.get("/files/a/b/c"));
    assertEquals("user 1 a/b", client.get("/user/1/a/b"));
    assertEquals("any a", client.get("/a"));
    assertEquals("any a/b/c", client.get("/a/b/c"));
  }

  @Test
  public void testAppAtRoot() throws Exception {
    check(start(null));
  }

  @Test
  public void testAppWithPath() throws Exception {
    check(start("/app"));
  }

  @Test
  public void testAppWithLongPath() throws Exception {
    check(start("/my/app"));
  }
}
