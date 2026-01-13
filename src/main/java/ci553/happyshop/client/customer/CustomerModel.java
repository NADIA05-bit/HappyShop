package ci553.happyshop.client.customer;

import ci553.happyshop.catalogue.Order;
import ci553.happyshop.catalogue.Product;
import ci553.happyshop.storageAccess.DatabaseRW;
import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.utility.StorageLocation;
import ci553.happyshop.utility.ProductListFormatter;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

 // when product has insufficient stock the trolley should display "insufficient stock"
public class CustomerModel {
    public CustomerView cusView;
    public DatabaseRW databaseRW; //Interface type, not specific implementation
                                  //Benefits: Flexibility: Easily change the database implementation.private final String clientId;

    private final String clientId;
    public CustomerModel(String clientId) {
        this.clientId = clientId;
    }

    private Product theProduct =null; // product found from search
    private ArrayList<Product> trolley =  new ArrayList<>(); // a list of products in trolley

    // Four UI elements to be passed to CustomerView for display updates.
    private String imageName = "imageHolder.jpg";                // Image to show in product preview (Search Page)
    private String displayLaSearchResult = "No Product was searched yet"; // Label showing search result message (Search Page)
    private String displayTaTrolley = "";                                // Text area content showing current trolley items (Trolley Page)
    private String displayTaReceipt = "";                                // Text area content showing receipt after checkout (Receipt Page)

    //SELECT input, description, image, unitPrice,inStock quantity
    void search() throws SQLException {
        String input = cusView.tfId.getText().trim();

            if (input.isEmpty()) {
                displayLaSearchResult = "Please enter a product ID or keyword";
                updateView();
                return;
            }

            //Exact product ID search
            Product exact = databaseRW.searchByProductId(input);

            if (exact != null) {
                theProduct = exact;

                if (exact.getStockQuantity() > 0) {
                    displayLaSearchResult = formatProductInfo(exact);
                } else {
                    displayLaSearchResult =
                            formatProductInfo(exact) + "\n\n⚠ OUT OF STOCK";
                }

                updateView();
                return;
            }

            // Keyword search (ID fragment or description)
            ArrayList<Product> matches = databaseRW.searchProduct(input);

            if (!matches.isEmpty()) {
                Product p = matches.get(0); // show first match
                theProduct = p;

                if (p.getStockQuantity() > 0) {
                    displayLaSearchResult = formatProductInfo(p);
                } else {
                    displayLaSearchResult =
                            formatProductInfo(p) + "\n\n⚠ OUT OF STOCK";
                }

                updateView();
                return;
            }

            // Nothing found
            theProduct = null;
            displayLaSearchResult = "No matching products found";
            updateView();
        }


    public void addToTrolley() {

        // No product searched
        if (theProduct == null) {
            displayLaSearchResult =
                    "Please search for a product before adding it to the trolley";
            updateView();
            return;
        }

        // Product exists but has NO stock
        if (theProduct.getStockQuantity() <= 0) {
            displayLaSearchResult =
                    "This product is currently out of stock and cannot be added";
            updateView();
            return;
        }

        // Safe to add
        trolley.add(theProduct);

        ArrayList<Product> organisedTrolley = getOrganisedTrolley();
        displayTaTrolley = ProductListFormatter.buildString(organisedTrolley);

        displayTaReceipt = "";
        updateView();
    }


    void checkOut() throws IOException, SQLException {
        if(!trolley.isEmpty()){
            // Group the products in the trolley by productId to optimize stock checking
            // Check the database for sufficient stock for all products in the trolley.
            // If any products are insufficient, the update will be rolled back.
            // If all products are sufficient, the database will be updated, and insufficientProducts will be empty.
            // Note: If the trolley is already organized (merged and sorted), grouping is unnecessary.
            ArrayList<Product> groupedTrolley= groupProductsById(trolley);
            ArrayList<Product> insufficientProducts= databaseRW.purchaseStocks(groupedTrolley);

            if(insufficientProducts.isEmpty()){ // If stock is sufficient for all products
                //get OrderHub and tell it to make a new Order
                OrderHub orderHub = OrderHub.getOrderHub(clientId);
                Order theOrder = orderHub.newOrder(trolley);
                trolley.clear();
                displayTaTrolley ="";
                displayTaReceipt = String.format(
                        "Order_ID: %s\nOrdered_Date_Time: %s\n%s",
                        theOrder.getOrderId(),
                        theOrder.getOrderedDateTime(),
                        ProductListFormatter.buildString(theOrder.getProductList())
                );
                System.out.println(displayTaReceipt);
            }
            else {
                // 1. Build a clear stock shortage message
                StringBuilder errorMsg = new StringBuilder();
                errorMsg.append("Checkout failed due to insufficient stock:\n\n");

                for (Product p : insufficientProducts) {
                    errorMsg.append("• ")
                            .append(p.getProductId())
                            .append(" ")
                            .append(p.getProductDescription())
                            .append("\n  Requested: ")
                            .append(p.getOrderedQuantity())
                            .append(", Available: ")
                            .append(p.getStockQuantity())
                            .append("\n\n");
                }

                // 2. Remove insufficient products from trolley
                for (Product insufficient : insufficientProducts) {
                    trolley.removeIf(p ->
                            p.getProductId().equals(insufficient.getProductId()));
                }
                theProduct=null;

                //TODO
                // Add the following logic here:
                // 1. Remove products with insufficient stock from the trolley.
                // 2. Trigger a message window to notify the customer about the insufficient stock, rather than directly changing displayLaSearchResult.
                //You can use the provided RemoveProductNotifier class and its showRemovalMsg method for this purpose.
                //remember close the message window where appropriate (using method closeNotifierWindow() of RemoveProductNotifier class)
                displayLaSearchResult = "Checkout failed due to insufficient stock for the following products:\n" + errorMsg.toString();
                System.out.println("stock is not enough");
            }
        }
        else{
            displayTaTrolley = "Your trolley is empty";
            System.out.println("Your trolley is empty");
        }
        updateView();
    }

    /**
     * Groups products by their productId to optimize database queries and updates.
     * By grouping products, we can check the stock for a given `productId` once, rather than repeatedly
     */
    private ArrayList<Product> groupProductsById(ArrayList<Product> proList) {
        Map<String, Product> grouped = new HashMap<>();
        for (Product p : proList) {
            String id = p.getProductId();
            if (grouped.containsKey(id)) {
                Product existing = grouped.get(id);
                existing.setOrderedQuantity(existing.getOrderedQuantity() + p.getOrderedQuantity());
            } else {
                // Make a shallow copy to avoid modifying the original
                grouped.put(id,new Product(p.getProductId(),p.getProductDescription(),
                        p.getProductImageName(),p.getUnitPrice(),p.getStockQuantity()));
            }
        }
        return new ArrayList<>(grouped.values());
    }

    private ArrayList<Product> getOrganisedTrolley() {
        ArrayList<Product> grouped = groupProductsById(this.trolley);

        // sort by Product ID (ascending)
        grouped.sort(java.util.Comparator.comparing(Product::getProductId));

        return grouped;
    }


    void cancel(){
        trolley.clear();
        displayTaTrolley="";
        updateView();
    }
    void closeReceipt(){
        displayTaReceipt="";
    }

    void updateView() {
        if(theProduct != null){
            imageName = theProduct.getProductImageName();
            String relativeImageUrl = StorageLocation.imageFolder +imageName; //relative file path, eg images/0001.jpg
            // Get the full absolute path to the image
            Path imageFullPath = Paths.get(relativeImageUrl).toAbsolutePath();
            imageName = imageFullPath.toUri().toString(); //get the image full Uri then convert to String
            System.out.println("Image absolute path: " + imageFullPath); // Debugging to ensure path is correct
        }
        else{
            imageName = "imageHolder.jpg";
        }
        cusView.update(imageName, displayLaSearchResult, displayTaTrolley,displayTaReceipt);
    }
     // extra notes:
     //Path.toUri(): Converts a Path object (a file or a directory path) to a URI object.
     //File.toURI(): Converts a File object (a file on the filesystem) to a URI object

    //for test only
    public ArrayList<Product> getTrolley() {
        return trolley;
    }
}
