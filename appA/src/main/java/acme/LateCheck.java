package acme;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;

// region:service
/** A bean: Spring creates it and passes in what it needs. */
@Service
public class LateCheck {

    private final ShopProperties shop;

    // Constructor injection: no @Autowired needed
    public LateCheck(ShopProperties shop) {
        this.shop = shop;
    }

    public boolean late(LocalDate expected, LocalDate delivered) {
        return ChronoUnit.DAYS.between(expected, delivered)
                > shop.lateAfterDays();
    }
}
// endregion:service
