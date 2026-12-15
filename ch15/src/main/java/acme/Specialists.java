package acme;

import org.springframework.ai.chat.client.ChatClient;

/** The order and policy agents, each with its own prompt. */
final class Specialists {

    static final String ORDERS = """
            You look up Acme orders. If the request has a
            4-digit order id, call getOrder with it, then copy
            the tool's answer word for word as your reply.
            If the request has no order id, reply NONE.""";

    static final String POLICY = """
            You know Acme's support policy:
            %s
            Quote only the rules that apply to the request.
            If no rule applies, reply NONE.""".formatted(Policy.TEXT);

    static final String WRITER = """
            You write short replies to Acme customers.
            Use only the facts you are given. Never promise
            an action that the facts do not show as done.""";

    private final ChatClient chat;
    private final SpringOrderTools tools;

    Specialists(ChatClient chat) {
        this(chat, new SpringOrderTools());
    }

    Specialists(ChatClient chat, SpringOrderTools tools) {
        this.chat = chat;
        this.tools = tools;
    }

    String orders(String request) {
        return chat.prompt().system(ORDERS)
                .user("Request: " + request)
                .tools(tools)
                .call().content();
    }

    String policy(String request) {
        return chat.prompt().system(POLICY)
                .user("Request: " + request)
                .call().content();
    }

    String write(String request, String orders, String policy) {
        return chat.prompt().system(WRITER).user("""
                Customer request: %s
                Order facts: %s
                Policy facts: %s
                Write the reply in at most four sentences."""
                .formatted(request, orders, policy))
                .call().content();
    }
}
