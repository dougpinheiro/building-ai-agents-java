package acme;

/** Orders whose carrier system fails the first few times. */
public class FlakyOrders extends Orders {

    private int failuresLeft;

    public FlakyOrders(int failures) {
        this.failuresLeft = failures;
    }

    @Override
    public Order changeAddress(String orderId, String address) {
        if (failuresLeft > 0) {
            failuresLeft--;
            throw new Retry.Transient("carrier system timed out");
        }
        return super.changeAddress(orderId, address);
    }
}
