package com.grocery.hardware;

import java.awt.*;
import java.awt.event.AWTEventListener;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * UniversalPOS / JavaPOS Barcode Scanner Interface.
 * Intercepts physical USB HID / Bluetooth barcode scanner keystroke bursts
 * (< 50ms inter-character latency ending in Enter) and provides a simulated
 * hardware trigger for live demonstration without physical peripheral hardware.
 *
 * Implements Slide 8 and Slide 9 Hardware Integration Architecture.
 */
public class BarcodeScannerHandler implements AWTEventListener {
    private static final long MAX_INTER_CHAR_DELAY_MS = 60; // Barcode scanners type rapidly (< 50ms)
    private static final BarcodeScannerHandler instance = new BarcodeScannerHandler();

    private final StringBuilder buffer = new StringBuilder();
    private long lastCharTimestamp = 0;
    private final List<BarcodeListener> listeners = new CopyOnWriteArrayList<>();
    private boolean listening = false;

    public interface BarcodeListener {
        void onBarcodeScanned(String barcode);
    }

    private BarcodeScannerHandler() {}

    public static BarcodeScannerHandler getInstance() {
        return instance;
    }

    /**
     * Starts listening for global keyboard events across the application.
     */
    public synchronized void startListening() {
        if (!listening) {
            Toolkit.getDefaultToolkit().addAWTEventListener(this, AWTEvent.KEY_EVENT_MASK);
            listening = true;
        }
    }

    /**
     * Stops listening for global keyboard events.
     */
    public synchronized void stopListening() {
        if (listening) {
            Toolkit.getDefaultToolkit().removeAWTEventListener(this);
            listening = false;
        }
    }

    public void addListener(BarcodeListener listener) {
        listeners.add(listener);
    }

    public void removeListener(BarcodeListener listener) {
        listeners.remove(listener);
    }

    /**
     * Intercepts physical hardware scanner keystrokes.
     */
    @Override
    public void eventDispatched(AWTEvent event) {
        if (!(event instanceof KeyEvent)) return;
        KeyEvent ke = (KeyEvent) event;

        if (ke.getID() == KeyEvent.KEY_TYPED) {
            char c = ke.getKeyChar();
            long now = System.currentTimeMillis();

            if (c == '\n' || c == '\r') {
                // Enter key received: finalize barcode if buffer has valid data
                if (buffer.length() >= 2) {
                    String scannedCode = buffer.toString().trim();
                    buffer.setLength(0);
                    notifyListeners(scannedCode);
                } else {
                    buffer.setLength(0);
                }
            } else if (!Character.isISOControl(c)) {
                // Check inter-character timing
                if (buffer.length() > 0 && (now - lastCharTimestamp) > MAX_INTER_CHAR_DELAY_MS) {
                    // Human typing latency detected, reset buffer
                    buffer.setLength(0);
                }
                buffer.append(c);
                lastCharTimestamp = now;
            }
        }
    }

    /**
     * Simulates a hardware barcode scan event (for live demonstration).
     */
    public void simulateScan(String barcode) {
        if (barcode == null || barcode.trim().isEmpty()) return;
        String clean = barcode.trim().toUpperCase();
        notifyListeners(clean);
    }

    private void notifyListeners(String barcode) {
        for (BarcodeListener l : listeners) {
            l.onBarcodeScanned(barcode);
        }
    }
}
