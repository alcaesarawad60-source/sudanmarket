package sd.sudan.market;

public class Listing {
    public String id;
    public String title;
    public String category;
    public String price;
    public String city;
    public String sellerName;
    public String sellerEmail;
    public long createdAt;

    public Listing() {
        // Required for Firestore
    }

    public Listing(String title, String category, String price, String city, String sellerName, String sellerEmail, long createdAt) {
        this.title = title;
        this.category = category;
        this.price = price;
        this.city = city;
        this.sellerName = sellerName;
        this.sellerEmail = sellerEmail;
        this.createdAt = createdAt;
    }
}
