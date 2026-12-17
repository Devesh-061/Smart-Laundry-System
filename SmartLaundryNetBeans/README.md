# Smart Laundry Facility Simulation

Java 17 Maven project for Apache NetBeans.

## Run in Apache NetBeans
1. Extract the ZIP file.
2. In NetBeans choose **File → Open Project** and select the `SmartLaundryNetBeans` folder.
3. Ensure the project uses JDK 17 or later.
4. Run `laundry.LaundryDashboard` for the graphical dashboard.
5. To run the console version, run `laundry.LaundrySimulation`. Add the program argument `congestion` to run the congestion scenario.

## Included requirements
- 50 customer threads with random arrival delays of 0–3 seconds.
- 6 washing machines, 4 dryers, and 2 payment kiosks, managed by fair semaphores.
- Random washing (4–6 seconds), drying (3–5 seconds), and payment (1–2 seconds).
- 5% washer and kiosk failure simulation with retries in normal mode.
- Congestion mode starts with both payment kiosks unavailable. At 30 queued customers the owner is called; after a 5-second response delay both kiosks are restored.
- Atomic statistics and a Swing dashboard updated through a listener interface (no global `System.out` redirection).

The simulation uses real-time delays, so a full run takes a little while. The congestion scenario can take longer due to the owner response delay.
