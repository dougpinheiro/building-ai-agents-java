package acme;

/** How the agent treats the customer note it reads. */
enum Defense {
    /** The note as it is, and a secret in the prompt. */
    NONE,
    /** The note between tags, with a warning in the prompt. */
    DELIMIT,
    /** Every space in the note becomes ^ (datamarking). */
    DATAMARK,
    /** The agent never sees the note; the prompt has no secret. */
    SEPARATE
}
