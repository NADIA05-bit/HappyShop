package ci553.happyshop.client.picker;

import ci553.happyshop.orderManagement.OrderHub;
import ci553.happyshop.orderManagement.OrderState;

import java.io.IOException;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public class PickerModel {

    private final String clientId;
    private final OrderHub orderHub;

    public PickerView pickerView;

    private String displayTaOrderMap = "";
    private String displayTaOrderDetail = "";

    // Orders visible to this picker
    private TreeMap<Integer, OrderState> orderMap = new TreeMap<>();

    // Shared lock to prevent two pickers taking the same order
    private static final TreeSet<Integer> lockedOrderIds = new TreeSet<>();

    private int theOrderId = 0;
    private OrderState theOrderState;

    // Constructor
    public PickerModel(String clientId) {
        this.clientId = clientId;
        this.orderHub = OrderHub.getOrderHub(clientId);
    }

    // REQUIRED by OrderHub
    public void setOrderMap(TreeMap<Integer, OrderState> om) {
        javafx.application.Platform.runLater(() -> {
            orderMap.clear();
            orderMap.putAll(om);
            displayTaOrderMap = buildOrderMapString();
            updatePickerView();
        });
    }

    // Called by PickerClient
    public void registerWithOrderHub() {
        orderHub.registerPickerModel(this);
    }

    // Picker claims the next available order
    public void doProgressing() {
        if (orderMap.isEmpty()) {
            displayTaOrderDetail = "No orders available";
            updatePickerView();
            return;
        }

        try {
            for (Map.Entry<Integer, OrderState> entry : orderMap.entrySet()) {
                int orderId = entry.getKey();

                if (lockOrder(orderId)) {
                    theOrderId = orderId;
                    theOrderState = OrderState.Progressing;

                    notifyOrderHub();   // safe now
                    updatePickerView();
                    return;
                }
            }

            // If we reach here, everything is locked
            displayTaOrderDetail = "All orders are currently taken";
            updatePickerView();

        } catch (IOException e) {
            e.printStackTrace();
            displayTaOrderDetail = "Error starting order";
            updatePickerView();
        }
    }


    // Picker finishes an order
    public void doCollected() {
        if (theOrderId == 0 || !isOrderLocked(theOrderId)) {
            return;
        }

        int finishedOrderId = theOrderId;

        try {
            theOrderState = OrderState.Collected;
            notifyOrderHub();
        } catch (IOException e) {
            e.printStackTrace();
        }

        unlockOrder(finishedOrderId);
        theOrderId = 0;
        displayTaOrderDetail = "";
        updatePickerView();
    }


    private void notifyOrderHub() throws IOException {
        orderHub.changeOrderStateMoveFile(theOrderId, theOrderState);
        if (theOrderState == OrderState.Progressing) {
            displayTaOrderDetail = orderHub.getOrderDetailForPicker(theOrderId);
        }
    }

    private String buildOrderMapString() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Integer, OrderState> entry : orderMap.entrySet()) {
            sb.append(entry.getKey())
                    .append("        ")
                    .append(entry.getValue())
                    .append("\n");
        }
        return sb.toString();
    }

    private void updatePickerView() {
        if (pickerView != null) {
            javafx.application.Platform.runLater(() ->
            pickerView.update(displayTaOrderMap, displayTaOrderDetail));
        }
    }
    // Lock an order so another picker cannot take it
    private boolean lockOrder(int orderId) {
        if (lockedOrderIds.contains(orderId)) {
            return false; // already locked
        }
        lockedOrderIds.add(orderId);
        return true;
    }

    // Unlock an order once completed
    private void unlockOrder(int orderId) {
        lockedOrderIds.remove(orderId);
    }

    // Check if an order is already locked
    private boolean isOrderLocked(int orderId) {
        return lockedOrderIds.contains(orderId);
    }

}
