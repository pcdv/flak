package flak.backend.jdk;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import flak.spi.HandlerSpec;
import flak.spi.RequestTracker;
import flak.spi.SPRequest;

/**
 * A HTTP handler that receives all requests on a given rootURI and dispatches
 * them to configured route handlers.
 *
 * @author pcdv
 */
public class Context implements HttpHandler {

  final String rootURI;

  /**
   * Handlers can be added while requests are being served.
   */
  final List<MethodHandler> handlers = new CopyOnWriteArrayList<>();

  final JdkApp app;

  /**
   * The static part of the routes of this context, relative to the app, e.g.
   * "/hello" for "/hello/:name", or "" at the root of the app.
   */
  private final String prefix;

  /**
   * Helps converting an absolute path to a relative path.
   */
  private final int rootURIOffset;

  Context(JdkApp app, String prefix, String rootURI) {
    this.app = app;
    this.prefix = prefix;
    this.rootURI = rootURI;
    this.rootURIOffset =
      rootURI.endsWith("/") ? rootURI.length() - 1 : rootURI.length();
  }

  /**
   * Registers a java method that must be called to process requests matching
   * specified URI (relative to rootURI).
   *
   * @param uri URI schema relative to rootURI (eg. "/:name"), or ""
   * @param spec the java method, and how to call it
   * @param obj the object on which the method must be invoked
   */
  public MethodHandler addHandler(String uri, HandlerSpec spec, Object obj) {
    MethodHandler handler = new MethodHandler(app, prefix, uri, spec, obj);
    handlers.add(handler);
    return handler;
  }

  public String getRootURI() {
    return rootURI;
  }

  /**
   * Finds the handler of a request that the server passed to this context. The
   * server picks the longest context the path starts with, even in the middle
   * of a segment ("/item" for "/items"), and whether or not a route of that
   * context accepts the request. If none does, the contexts above get a chance.
   */
  private MethodHandler findHandler(JdkRequest req, String path) {
    for (Context c = this; c != null; c = app.getParentContext(c.prefix)) {
      String relativePath = c.makeRelativePath(path);
      if (!relativePath.isEmpty() && !relativePath.startsWith("/"))
        continue;

      req.setContextRelativePath(relativePath);
      MethodHandler h = c.find(req, false);
      if (h == null)
        h = c.find(req, true);
      if (h != null)
        return h;
    }
    return null;
  }

  /**
   * Returns the first handler applicable to the request among the fallback
   * ones or the others: fallbacks are only tried when no other applies.
   */
  private MethodHandler find(SPRequest req, boolean fallback) {
    for (MethodHandler h : handlers) {
      if (h.isFallback() == fallback && h.isApplicable(req))
        return h;
    }
    return null;
  }

  public void handle(HttpExchange r) throws IOException {
    RequestTracker tracker = new RequestTracker();
    String path = r.getRequestURI().getPath();
    JdkRequest req =
      new JdkRequest(app, app.relativePath(path), makeRelativePath(path), r);
    try {
      app.handle(req, request -> {
        MethodHandler h = findHandler(req, path);
        if (h == null)
          return false;
        h.processResponse(req, h.execute(request));
        return true;
      });
    }
    finally {
      try {
        req.finish();
      }
      finally {
        app.fireEnd(req, tracker);
      }
    }
  }

  /**
   * Returns the URI relative to this context. E.g. if rootURI is "/app1/foo"
   * and URI is "/app1/foo/bar", this will return "/bar".
   */
  private String makeRelativePath(String uri) {
    return uri.substring(rootURIOffset);
  }
}
