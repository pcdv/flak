package flask.test;

import flak.Form;
import flak.annotations.Post;
import flak.annotations.Route;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * A client may send non-ASCII characters without url-encoding them. They are
 * read as UTF-8, whatever the default charset of the JVM, which is not UTF-8
 * on Windows before Java 18.
 */
public class FormCharsetTest extends AbstractAppTest {

  @Post
  @Route("/form")
  public String form(Form f) {
    return String.valueOf("\u00e9t\u00e9".equals(f.get("season")));
  }

  @Test
  public void testUnencodedUtf8() throws Exception {
    assertEquals("true", client.post("/form", "season=\u00e9t\u00e9"));
    assertEquals("true", client.post("/form", "season=%C3%A9t%C3%A9"));
  }
}
