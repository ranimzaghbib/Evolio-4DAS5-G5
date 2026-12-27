package tn.esprit.evolio.enrollment.client.feign.dto;

/**
 * DTO de désérialisation de la réponse GET /api/courses/{id} du Course Service.
 *
 * Contient uniquement les champs nécessaires à Enrollment Service.
 * Les champs non mappés (description, level, language, modules…) sont ignorés
 * par Jackson lors de la désérialisation.
 *
 * id    : ObjectId MongoDB sérialisé en String (ex. "6b3026445f382e7b248c5737")
 * title : titre du cours, snapshotté dans Enrollment.courseTitle
 * price : Double, nullable — null ou <= 0 signifie cours gratuit
 */
public class CourseResponse {

    private String id;
    private String title;
    private Double price;

    public CourseResponse() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }
}
