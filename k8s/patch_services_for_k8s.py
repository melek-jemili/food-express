#!/usr/bin/env python
"""Prepare les 5 services Spring pour Kubernetes + Prometheus/Grafana. Idempotent.

  - pom.xml            : ajoute micrometer-registry-prometheus
  - application.yml    : expose /actuator/prometheus, active les probes liveness/readiness,
                         ajoute le tag `application` et les histogrammes de latence HTTP
  - SecurityConfig     : autorise /actuator/prometheus sans JWT (endpoint interne au cluster,
                         non route par la gateway ni par l'Ingress)

Usage : python k8s/patch_services_for_k8s.py [racine_du_projet]   (defaut : dossier parent de k8s/)
"""
import re
import sys
from pathlib import Path

root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent
SERVICES = {"api-gateway": "gateway/SecurityConfig.java",
            "user-service": "user/config/SecurityConfig.java",
            "restaurant-service": "restaurant/config/SecurityConfig.java",
            "order-service": "order/config/SecurityConfig.java",
            "delivery-service": "delivery/config/SecurityConfig.java"}

DEP = "    <dependency><groupId>io.micrometer</groupId><artifactId>micrometer-registry-prometheus</artifactId></dependency>\n"
MGMT_OLD = re.compile(r"management:\n  endpoints:\n    web:\n      exposure:\n        include: health[ \t]*\n?")
MGMT_NEW = """management:
  endpoints:
    web:
      exposure:
        include: health,prometheus
  endpoint:
    health:
      probes:
        enabled: true
  metrics:
    tags:
      application: ${spring.application.name}
    distribution:
      percentiles-histogram:
        http.server.requests: true
"""


def edit(path, fn, label):
    if not path.exists():
        print(f"  ! {path} introuvable")
        return
    old = path.read_text(encoding="utf-8")
    new = fn(old)
    if new is None:
        print(f"  ! {label}: motif non reconnu dans {path.name}, a modifier a la main")
    elif new == old:
        print(f"  = {label}: deja a jour")
    else:
        path.write_text(new, encoding="utf-8")
        print(f"  + {label}")


def pom(t):
    if "micrometer-registry-prometheus" in t:
        return t
    return t.replace("</dependencies>", DEP + "  </dependencies>", 1) if "</dependencies>" in t else None


def yml(t):
    if "health,prometheus" in t:
        return t
    new, n = MGMT_OLD.subn(MGMT_NEW, t, count=1)
    return new if n else None


def sec(t):
    if "/actuator/prometheus" in t:
        return t
    return t.replace('"/actuator/health/**"', '"/actuator/health/**", "/actuator/prometheus"', 1) if '"/actuator/health/**"' in t else None


for svc, sec_path in SERVICES.items():
    print(svc)
    edit(root / svc / "pom.xml", pom, "pom.xml")
    edit(root / svc / "src/main/resources/application.yml", yml, "application.yml")
    edit(root / svc / "src/main/java/com/foodexpress" / sec_path, sec, "SecurityConfig")
