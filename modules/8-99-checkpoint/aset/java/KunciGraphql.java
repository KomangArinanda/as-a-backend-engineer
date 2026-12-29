package lab.idp.toko;

import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Meneruskan header Authorization ke resolver GraphQL. */
@Component
class KunciGraphql implements WebGraphQlInterceptor {
    @Override
    public Mono<WebGraphQlResponse> intercept(WebGraphQlRequest request, Chain chain) {
        String kunci = request.getHeaders().getFirst("Authorization");
        if (kunci != null) {
            request.configureExecutionInput((input, builder) ->
                    builder.graphQLContext(c -> c.put("kunci", kunci)).build());
        }
        return chain.next(request);
    }
}
