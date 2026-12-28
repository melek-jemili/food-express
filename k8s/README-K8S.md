# FoodExpress sur Kubernetes avec monitoring Grafana

## Contenu

k8s/
  deploy.sh                       deploiement complet (images, Dapr, Prometheus/Grafana, application)
  patch_services_for_k8s.py       prepare les 5 services Spring (metriques, probes)
  manifests/                      namespace, secrets, PostgreSQL, RabbitMQ, composant Dapr, services, gateway, frontend, Ingress, HPA
  monitoring/                     values Helm, ServiceMonitors, alertes, dashboard Grafana
  loadtest/k6.js                  test de charge

A placer dans le dossier k8s/ a la racine du projet (a cote de docker-compose.yml, frontend/, user-service/, ...).

## Prerequis

Docker, kubectl, helm 3, Python 3 et un cluster local : minikube (recommande) ou kind. Prevoir environ 6 Go de RAM pour le cluster.
minikube : `minikube start --cpus=4 --memory=6144`.

## Demarrage

    k8s/deploy.sh minikube        # ou : kind, ou REGISTRY=host/projet k8s/deploy.sh registry

Le script : (1) patche les services, (2) construit les images foodexpress/<service>:1.0.0 et le frontend avec VITE_API_URL=http://foodexpress.local, (3) les charge dans le cluster, (4) installe Dapr 1.14.4 et kube-prometheus-stack, (5) applique les manifests, (6) applique le monitoring.

Ensuite, ajouter `<IP> foodexpress.local` dans /etc/hosts (minikube : IP de `minikube ip`, ou 127.0.0.1 avec `minikube tunnel`). Pour kind, installer ingress-nginx au prealable (voir la documentation de kind).
Charger les restaurants : python3 seed_restaurants.py --base-url http://foodexpress.local

## Architecture dans le cluster

- Ingress nginx : `/` vers frontend, `/api` vers api-gateway. Un seul hote, donc pas de CORS.
- Les services n'ont pas de port expose hors du cluster. /actuator n'est pas route par l'Ingress.
- Dapr : les sidecars sont injectes par annotations (restaurant, order, delivery). Le composant Pub/Sub RabbitMQ lit sa chaine de connexion dans un Secret Kubernetes.
- PostgreSQL et RabbitMQ : StatefulSets avec volumes persistants (2 Go et 1 Go).
- Chaque service a des probes startup, liveness et readiness (/actuator/health/...), des requests/limits, et le secret JWT_SECRET en variable d'environnement depuis un Secret.
- HPA sur api-gateway et order-service (CPU 70 %, 1 a 3 replicas, metrics-server requis).

## Monitoring

    kubectl -n monitoring port-forward svc/monitoring-grafana 3001:80

Ouvrir http://localhost:3001 (admin, mot de passe `grafana.adminPassword` dans monitoring/values-kube-prometheus-stack.yaml, a changer). Dashboard : "FoodExpress - Charge et requetes".

Le dashboard montre : pods prets, requetes par seconde (par service et par code HTTP), taux d'erreurs 5xx, latence p95 (par service et par endpoint), CPU et memoire par pod, heap JVM, connexions DB, messages en attente dans RabbitMQ, redemarrages de pods. Le filtre "Service" en haut selectionne un ou plusieurs services.

Sources des metriques : /actuator/prometheus de chaque service (Micrometer), cAdvisor et kube-state-metrics (fournis par kube-prometheus-stack), RabbitMQ (port 15692), sidecars Dapr (port 9090, collectes mais sans panneau dedie).
Alertes (PrometheusRule) : cible indisponible, plus de 5 % d'erreurs 5xx, latence p95 superieure a 1 s, pod qui redemarre en boucle. Elles apparaissent dans Grafana, rubrique Alerting.

## Test de charge

    k6 run -e BASE_URL=http://foodexpress.local k8s/loadtest/k6.js

Monte jusqu'a 50 utilisateurs virtuels pendant 5 minutes. Cree de vraies commandes (client1). Observer le dashboard et `kubectl -n foodexpress get hpa -w`.

## Modifications apportees aux services par le patch

Pour chaque service : dependance micrometer-registry-prometheus (pom.xml) ; dans application.yml, exposition de /actuator/prometheus, probes, tag `application` et histogrammes de latence HTTP ; dans SecurityConfig, autorisation sans JWT de /actuator/prometheus. Le patch est idempotent. Il faut reconstruire les images apres l'avoir applique (deploy.sh le fait).

## Limites connues

- Non teste sur un cluster reel : les manifests ont ete verifies syntaxiquement seulement. Envoyer la sortie de `kubectl -n foodexpress get pods` et `kubectl describe` en cas de probleme.
- /actuator/prometheus est ouvert a tous les pods du cluster. Ajouter une NetworkPolicy limitant l'acces au namespace monitoring si necessaire. Meme remarque pour /dapr/** (appele par le sidecar).
- Secrets de developpement dans manifests/01-secrets.yaml : a remplacer (kubectl create secret ou un gestionnaire de secrets). Ne pas versionner ce fichier avec de vraies valeurs.
- Un seul replica par service au depart : le schema est cree par Hibernate (ddl-auto=update) et plusieurs demarrages simultanes pourraient se concurrencer. Introduire Flyway avant de monter en replicas fixes. Les HPA passent a 3 replicas apres le premier demarrage.
- Les metriques metier (commandes creees par minute, etc.) ne sont pas incluses : a ajouter avec des compteurs Micrometer dans order-service.
- RabbitMQ en un seul noeud, sans haute disponibilite. Les versions du chart kube-prometheus-stack ne sont pas figees : les fixer avec --version pour des deploiements reproductibles.

## Nettoyage

    kubectl delete ns foodexpress
    helm uninstall monitoring -n monitoring && helm uninstall dapr -n dapr-system
