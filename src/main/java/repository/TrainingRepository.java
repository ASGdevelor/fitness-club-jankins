
package repository;

import model.Training;
import java.util.Collection;

public interface TrainingRepository {
    void save(Training training);
    Training findById(int id);
    Collection<Training> findAll();
}
