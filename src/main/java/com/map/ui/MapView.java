package com.map.ui;

import com.map.entity.Marker;
import com.map.service.MarkerService;
import com.vaadin.flow.component.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.JavaScript;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.*;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.util.List;

@Route("")
@AnonymousAllowed
@JavaScript("https://unpkg.com/leaflet@1.9.4/dist/leaflet.js")
@StyleSheet("https://unpkg.com/leaflet@1.9.4/dist/leaflet.css")
public class MapView extends VerticalLayout {

    private final MarkerService svc;
    private final Div mapDiv = new Div();
    private final Grid<Marker> grid = new Grid<>(Marker.class, false);
    private final TextField lblField = new TextField("Label");
    private double pendingLat = 0, pendingLng = 0;
    private boolean hasPending = false;

    public MapView(MarkerService svc) {
        this.svc = svc;
        setSizeFull();
        setPadding(false);
        setSpacing(false);

        mapDiv.setId("map");
        mapDiv.getStyle()
            .set("width", "100%")
            .set("height", "500px")
            .set("flex-shrink", "0");

        grid.addColumn(Marker::getId).setHeader("ID").setWidth("60px").setFlexGrow(0);
        grid.addColumn(Marker::getLabel).setHeader("Label");
        grid.addColumn(m -> String.format("%.5f", m.getLat())).setHeader("Lat");
        grid.addColumn(m -> String.format("%.5f", m.getLng())).setHeader("Lng");
        grid.addComponentColumn(m -> {
            var btn = new Button("Delete");
            btn.addClickListener(e -> {
                svc.delete(m.getId());
                refresh();
            });
            return btn;
        }).setHeader("Action");

        // Center map on grid item click
        grid.addSelectionListener(e -> {
            e.getFirstSelectedItem().ifPresent(marker -> {
                centerMapOnMarker(marker.getLat(), marker.getLng());
            });
        });

        lblField.setPlaceholder("Click map to pin, then save");
        lblField.setWidth("220px");

        var saveBtn = new Button("Save Marker", e -> saveMarker());
        var bar = new HorizontalLayout(lblField, saveBtn);
        bar.setAlignItems(FlexComponent.Alignment.END);
        bar.setPadding(true);

        add(mapDiv, bar, grid);
        expand(grid);

        addAttachListener(ev -> initMap());
    }

    private void initMap() {
        List<Marker> markers = svc.getAll();
        StringBuilder markersJs = new StringBuilder("[");
        for (Marker m : markers) {
            markersJs.append(String.format("{id:%d,label:%s,lat:%f,lng:%f},",
                m.getId(),
                "\"" + m.getLabel().replace("\"", "\\\"") + "\"",
                m.getLat(), m.getLng()));
        }
        markersJs.append("]");

        String js = """
            (function() {
              if (window._mapInitialized) {
                window._leafletMap.remove();
              }
              var map = L.map('map').setView([-6.9175, 107.6191], 13);
              window._leafletMap = map;
              window._mapInitialized = true;
              L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
                attribution: '© OpenStreetMap contributors'
              }).addTo(map);

              var markers = %s;
              markers.forEach(function(m) {
                L.marker([m.lat, m.lng]).addTo(map)
                  .bindPopup('<b>' + m.label + '</b><br>(' + m.lat.toFixed(5) + ', ' + m.lng.toFixed(5) + ')');
              });

              map.on('click', function(e) {
                window._pendingLat = e.latlng.lat;
                window._pendingLng = e.latlng.lng;
                if (window._tempMarker) window._tempMarker.remove();
                window._tempMarker = L.marker([e.latlng.lat, e.latlng.lng])
                  .addTo(map)
                  .bindPopup('New pin — fill label and save').openPopup();
                $0.$server.onMapClick(e.latlng.lat, e.latlng.lng);
              });
            })();
            """.formatted(markersJs);

        getElement().executeJs(js, this);
    }

    @ClientCallable
    public void onMapClick(double lat, double lng) {
        pendingLat = lat;
        pendingLng = lng;
        hasPending = true;
        Notification.show(String.format("Pinned (%.5f, %.5f) — enter label and save", lat, lng), 3000,
            Notification.Position.BOTTOM_START);
    }

    private void saveMarker() {
        if (!hasPending) {
            Notification.show("Click on the map first", 2000, Notification.Position.MIDDLE);
            return;
        }
        String lbl = lblField.getValue().isBlank() ? "Marker" : lblField.getValue().trim();
        svc.save(lbl, pendingLat, pendingLng);
        lblField.clear();
        hasPending = false;
        refresh();
    }

    private void refresh() {
        grid.setItems(svc.getAll());
        initMap();
    }

    private void centerMapOnMarker(double lat, double lng) {
        String js = String.format("""
            (function() {
              if (window._leafletMap) {
                window._leafletMap.setView([%f, %f], 13);
              }
            })();
            """, lat, lng);
        getElement().executeJs(js);
    }
}
