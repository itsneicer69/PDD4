package supermaxi;

public class Proveedor {

    private int id;
    private String ruc;
    private String razonSocial;
    private String telefono;
    private String correo;
    private int version;   // la usamos para el control optimista

    public Proveedor() {
    }

    public Proveedor(String ruc, String razonSocial, String telefono, String correo) {
        this.ruc = ruc;
        this.razonSocial = razonSocial;
        this.telefono = telefono;
        this.correo = correo;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }

    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    @Override
    public String toString() {
        return ruc + " - " + razonSocial + " (v" + version + ")";
    }
}
