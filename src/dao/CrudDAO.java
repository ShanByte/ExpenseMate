package dao;

import java.sql.SQLException;
import java.util.List;

/**
 * Generic Data Access Object (DAO) interface defining standard CRUD operations.
 * Implemented by ExpenseDAO and ReceivableDAO to demonstrate Java interfaces,
 * generics, and consistent persistence contracts.
 *
 * @param <T> model entity type handled by the DAO
 */
public interface CrudDAO<T> {

    int insert(T entity) throws SQLException;

    T findById(int id) throws SQLException;

    List<T> findAll() throws SQLException;

    boolean update(T entity) throws SQLException;

    boolean delete(int id) throws SQLException;
}
