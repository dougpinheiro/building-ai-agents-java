package acme;

import java.util.List;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.stereotype.Component;

/** GET lists the requests; POST {"id":"R-1","approve":true}. */
@Component
@Endpoint(id = "refunds")
public class RefundsEndpoint {

    private final RefundDesk desk;

    public RefundsEndpoint(RefundDesk desk) {
        this.desk = desk;
    }

    @ReadOperation
    public List<RefundDesk.Request> list() {
        return desk.all();
    }

    @WriteOperation
    public RefundDesk.Request decide(String id, boolean approve) {
        return desk.decide(id, approve);
    }
}
