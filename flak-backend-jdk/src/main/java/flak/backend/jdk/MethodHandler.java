package flak.backend.jdk;

import flak.spi.AbstractMethodHandler;
import flak.spi.HandlerSpec;

/**
 * Handles a request submitted by the Context, if compatible with the HTTP
 * method and URI schema.
 *
 * @author pcdv
 */
public class MethodHandler extends AbstractMethodHandler {

  private static final String[] EMPTY = {};

  /**
   * @param prefix the static part of the route, relative to the app, or ""
   * @param uri    the rest of the route, e.g. "/:name", or ""
   */
  MethodHandler(JdkApp app, String prefix, String uri, HandlerSpec spec, Object target) {
    super(app,
          prefix.isEmpty() && uri.isEmpty() ? "/" : prefix + uri,
          uri.isEmpty() ? EMPTY : uri.substring(1).split("/"),
          spec,
          target);
  }
}
