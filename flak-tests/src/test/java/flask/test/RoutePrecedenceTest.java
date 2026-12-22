package flask.test;

import flak.Request;
import flak.annotations.Post;
import flak.annotations.Route;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;

/**
 * Which route gets a request when the static parts of several routes overlap:
 * the most specific one that accepts it, comparing whole path segments. The
 * JDK backend used to stop at the longest static part that the path starts
 * with, even in the middle of a segment.
 */
public class RoutePrecedenceTest extends AbstractAppTest {

  @Route("/item/:id")
  public String item(String id) {
    return "item " + id;
  }

  @Post
  @Route("/item/search")
  public String search() {
    return "search";
  }

  @Route("/item/new/form")
  public String form() {
    return "form";
  }

  @Route("/item/:id/details")
  public String details(String id) {
    return "details " + id;
  }

  @Route("/:page")
  public String page(String page, Request req) {
    return "page " + page + " " + req.getRoute();
  }

  @Test
  public void mostSpecificRouteWins() throws Exception {
    assertEquals("item 1", client.get("/item/1"));
    assertEquals("form", client.get("/item/new/form"));
    assertEquals("search", client.post("/item/search", ""));
  }

  @Test
  public void staticPartMatchesWholeSegments() throws Exception {
    assertEquals("page items /:page", client.get("/items"));
    TestUtil.assertFails(() -> client.get("/items/1"), "404");
  }

  @Test
  public void lessSpecificRouteGetsWhatOthersDoNotAccept() throws Exception {
    // "/item/search" only accepts POST
    assertEquals("item search", client.get("/item/search"));
    // "/item/new" is only the start of a route
    assertEquals("details new", client.get("/item/new/details"));
    assertEquals("page item /:page", client.get("/item"));
  }

  @Test
  public void routesAreReportedAsDeclared() {
    List<String> routes = app.getHandlers().map(h -> h.getRoute()).sorted().collect(Collectors.toList());
    assertEquals(List.of("/:page", "/item/:id", "/item/:id/details", "/item/new/form", "/item/search"),
                 routes);
    assertEquals("page", app.getHandler("GET", "/:page").getJavaMethod().getName());
  }
}
