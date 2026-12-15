# Chapter 15 code: testing agents

The Spring AI crew of Chapter 14 with an evaluation set and judges.

- resources/evals/support.json: six cases (request, order, one
  question for the judge, words that must and must not appear)
- resources/evals/labeled-replies.txt: the 90 replies of Chapter 14,
  labelled RIGHT or WRONG by hand, with a reason for each WRONG
- Judge: findings judge (two prompts) and one-question judge
- JudgeCalibration + Agreement: measure a judge against the labels
- EvalRunner: run the crew on the set, words first, then the judge
- SupportEvalTest (@Tag("eval")): the regression gate

    mvn test                                          # 6 tests, no Ollama
    mvn test -Deval.excluded= -Dgroups=eval           # the gate, real model
    java -cp target/classes:<classpath> acme.JudgeCalibration llama3.1:8b question
    java -cp target/classes acme.Agreement measurements/judge-*.txt

Needs Ollama on http://localhost:11434 with llama3.2 and llama3.1:8b
for everything except mvn test. measurements/ holds every judge's
verdicts, run times, the agreement table and the gate runs.
