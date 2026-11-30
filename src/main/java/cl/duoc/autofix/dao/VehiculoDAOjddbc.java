package cl.duoc.autofix.dao;
import cl.duoc.autofix.conexion.ConexionBD;
import cl.duoc.autofix.model.Auto;
import cl.duoc.autofix.model.Vehiculo;
import cl.duoc.autofix.model.Furgon;


import javax.xml.transform.Result;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class VehiculoDAOjddbc  implements VehiculoDAO {
    // JOIN con tipo_vehiculo por id_tipo para saber si la fila es Auto o Furgón
    private static final String SQL_SELECT =
            "SELECT v.id, t.descripcion AS tipo, v.marca, v.anio_fabricacion, v.kilometraje, "
                    + "v.modelo, v.garantia_fabrica, v.garantia_activa, v.capacidad_carga "
                    + "FROM vehiculo v INNER JOIN tipo_vehiculo t ON v.id_tipo = t.id_tipo "
                    + "ORDER BY v.id";

    // El id_tipo se obtiene del catálogo según la descripción ("Auto" / "Furgón")
    private static final String SQL_INSERT =
            "INSERT INTO vehiculo (id_tipo, marca, anio_fabricacion, kilometraje, "
                    + "modelo, garantia_fabrica, garantia_activa, capacidad_carga) "
                    + "VALUES ((SELECT id_tipo FROM tipo_vehiculo WHERE descripcion = ?), ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE vehiculo SET id_tipo = (SELECT id_tipo FROM tipo_vehiculo WHERE descripcion = ?), "
                    + "marca = ?, anio_fabricacion = ?, kilometraje = ?, "
                    + "modelo = ?, garantia_fabrica = ?, garantia_activa = ?, capacidad_carga = ? "
                    + "WHERE id = ?";

    private static final String SQL_DELETE = "DELETE FROM vehiculo WHERE id = ?";


    @Override
    public List<Vehiculo> obtenerTodos() throws PersistenciaException {
        List<Vehiculo> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_SELECT);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(construirVehiculo(rs));
            }
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No se pudo obtener la lista de vehículos desde la base de datos.", e);
        }
        return lista;
    }


    @Override
    public void insertar(Vehiculo vehiculo) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            asignarParametros(ps, vehiculo);
            ps.executeUpdate();

            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    vehiculo.setId(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No se pudo insertar el vehículo en la base de datos.", e);
        }
    }


    @Override
    public void actualizar(Vehiculo vehiculo) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE)) {

            asignarParametros(ps, vehiculo);
            ps.setInt(9, vehiculo.getId());

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No se pudo actualizar: no existe un vehículo con id " + vehiculo.getId() + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No se pudo actualizar el vehículo en la base de datos.", e);
        }
    }


    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_DELETE)) {

            ps.setInt(1, id);

            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException(
                        "No se pudo eliminar: no existe un vehículo con id " + id + ".");
            }
        } catch (SQLException e) {
            throw new PersistenciaException(
                    "No se pudo eliminar el vehículo de la base de datos.", e);
        }
    }




    private Vehiculo construirVehiculo(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        String marca = rs.getString("marca");
        int anio = rs.getInt("anio_fabricacion");
        int km = rs.getInt("kilometraje");

        Vehiculo v;
        if (Auto.TIPO.equals(tipo)) {
            v = new Auto(marca, anio, km,
                    rs.getString("modelo"),
                    rs.getBoolean("garantia_fabrica"),
                    rs.getBoolean("garantia_activa"));
        } else if (Furgon.TIPO.equals(tipo)) {
            v = new Furgon(marca, anio, km, rs.getDouble("capacidad_carga"));
        } else {
            throw new SQLException("Tipo de vehículo desconocido: " + tipo);
        }
        v.setId(rs.getInt("id"));
        return v;
    }


    private void asignarParametros(PreparedStatement ps, Vehiculo v) throws SQLException {
        ps.setString(1, v.getTipo());
        ps.setString(2, v.getMarca());
        ps.setInt(3, v.getAnioFabricacion());
        ps.setInt(4, v.getKilometraje());

        if (v instanceof Auto a) {
            ps.setString(5, a.getModelo());
            ps.setBoolean(6, a.isGarantiaFabrica());
            ps.setBoolean(7, a.isGarantiaActiva());
            ps.setNull(8, Types.DECIMAL);
        } else if (v instanceof Furgon f) {
            ps.setNull(5, Types.VARCHAR);
            ps.setNull(6, Types.BOOLEAN);
            ps.setNull(7, Types.BOOLEAN);
            ps.setDouble(8, f.getCapacidadCarga());
        }
    }
}


