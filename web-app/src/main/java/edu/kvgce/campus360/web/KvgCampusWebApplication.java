package edu.kvgce.campus360.web;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.Theme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Theme("kvg-campus")
@SpringBootApplication
public class KvgCampusWebApplication implements AppShellConfigurator {
    public static void main(String[] args) {
        SpringApplication.run(KvgCampusWebApplication.class, args);
    }
}
