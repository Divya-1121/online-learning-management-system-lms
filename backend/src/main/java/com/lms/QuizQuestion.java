package com.lms;

import jakarta.persistence.*;

@Entity
@Table(name = "quiz_question")
class QuizQuestion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long quizId;

    @Column(length = 2000)
    String prompt;

    @Column(length = 4000)
    String optionsJson;

    int correctOption;

    public QuizQuestion() {}
    QuizQuestion(Long quizId, String prompt, String optionsJson, int correctOption) {
        this.quizId = quizId;
        this.prompt = prompt;
        this.optionsJson = optionsJson;
        this.correctOption = correctOption;
    }

    public Long getId() { return id; }
    public Long getQuizId() { return quizId; }
    public String getPrompt() { return prompt; }
    public String getOptionsJson() { return optionsJson; }
    public int getCorrectOption() { return correctOption; }
}
