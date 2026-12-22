package flask.test;

import flak.Response;
import flak.annotations.Compress;
import flak.annotations.Route;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/**
 * The names of headers are not case-sensitive.
 */
public class ResponseHeaderCaseTest extends AbstractAppTest {

  @Compress
  @Route("/encoded")
  public String encoded(Response resp) {
    assertFalse(resp.hasResponseHeader("X-Missing"));
    resp.addHeader("content-encoding", "identity");
    return "x".repeat(10_000);
  }

  /**
   * Flak does not compress what the handler says is already encoded.
   */
  @Test
  public void testEncodingSetInLowerCase() throws Exception {
    assertEquals("x".repeat(10_000), client.get("/encoded"));
    assertEquals("identity", client.getLastConnection().getContentEncoding());
  }
}
