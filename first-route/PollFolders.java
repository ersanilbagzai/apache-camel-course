import org.apache.camel.builder.RouteBuilder;

public class PollFolders extends RouteBuilder {

    @Override
    public void configure() {

        routeTemplate("poll-folder")
            .templateParameter("dir")
            .from("file:{{dir}}")
            .log("From {{dir}}: ${header.CamelFileName}");

        templatedRoute("poll-folder")
            .routeId("poll-orders")
            .parameter("dir", "orders");

        templatedRoute("poll-folder")
            .routeId("poll-returns")
            .parameter("dir", "returns");
    }
}
