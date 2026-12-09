package com.evolio.quizservice.dto;

import com.evolio.quizservice.entity.Option;
import com.evolio.quizservice.entity.Question;
import com.evolio.quizservice.entity.Quiz;

import java.util.List;

// Ce que l'étudiant reçoit pour passer un quiz : jamais le champ "correct" des options
public record QuizPlayResponse(Long id, String title, String courseId, String courseTitle, String courseDescription, String courseLevel, Integer duration,
                               Integer passingScore, List<QuestionView> questions) {

    public record QuestionView(Long id, String text, Integer points, List<OptionView> options) {
        static QuestionView from(Question q) {
            return new QuestionView(q.getId(), q.getText(), q.getPoints(),
                    q.getOptions().stream().map(OptionView::from).toList());
        }
    }

    public record OptionView(Long id, String text) {
        static OptionView from(Option o) {
            return new OptionView(o.getId(), o.getText());
        }
    }

    public static QuizPlayResponse from(Quiz quiz) {
        return new QuizPlayResponse(quiz.getId(), quiz.getTitle(), quiz.getCourseId(), quiz.getCourseTitle(), quiz.getCourseDescription(), quiz.getCourseLevel(), quiz.getDuration(),
                quiz.getPassingScore(), quiz.getQuestions().stream().map(QuestionView::from).toList());
    }
}
