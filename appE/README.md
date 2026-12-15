# Appendix E code: the book's calls in one place

- Recipes: a call, per-call options, structured output, tools with
  identity and the call limit, session memory, streaming
- Tools: a @Tool with ToolContext; CardGuard: a call and stream advisor
- CheatsheetApp: runs each recipe once against the local model
- RecipesTest: 8 tests with ScriptedModel, no network

    mvn test
    mvn package && java -jar target/cheatsheet-1.0.0.jar   # needs Ollama with llama3.2 and llama3.2:1b

Output of one run: measurements/run.txt
