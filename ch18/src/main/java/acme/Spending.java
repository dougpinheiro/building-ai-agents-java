package acme;

/** How much of today's money is gone. */
interface Spending {

    boolean overSoftLimit();

    boolean overHardLimit();
}
