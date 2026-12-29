package lab.idp.toko;

import java.util.List;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.graphql.data.method.annotation.ContextValue;
import org.springframework.stereotype.Controller;

/** Layar "Pesanan saya". */
@Controller
class PesananGraphql {
    private final Data data;

    PesananGraphql(Data data) {
        this.data = data;
    }

    @QueryMapping
    List<Data.Pesanan> pesananSaya(@ContextValue(name = "kunci", required = false) String kunci) {
        return data.milik(Pengguna.dari(kunci));
    }

    @SchemaMapping
    List<Data.Item> item(Data.Pesanan pesanan) {
        return data.item(pesanan.id());
    }
}
