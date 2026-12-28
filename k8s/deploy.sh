#!/usr/bin/env bash
# Deploiement complet de FoodExpress sur Kubernetes + monitoring Prometheus/Grafana.
# Usage : k8s/deploy.sh [minikube|kind|registry]     (REGISTRY=monregistry.io/team pour le mode registry)
set -euo pipefail

TARGET="${1:-minikube}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
K8S="$ROOT/k8s"
HOST="foodexpress.local"
TAG="1.0.0"
SERVICES=(user-service restaurant-service order-service delivery-service api-gateway)

for t in docker kubectl helm; do command -v "$t" >/dev/null || { echo "Outil manquant : $t"; exit 1; }; done
[ "$TARGET" = registry ] && [ -z "${REGISTRY:-}" ] && { echo "Mode registry : definir REGISTRY=host/projet"; exit 1; }

echo "==> 1/6 Preparation des services (metriques + probes)"
python "$K8S/patch_services_for_k8s.py" "$ROOT"

echo "==> 2/6 Construction des images"
for s in "${SERVICES[@]}"; do docker build -t "foodexpress/$s:$TAG" "$ROOT/$s"; done
docker build -t "foodexpress/frontend:$TAG" --build-arg "VITE_API_URL=http://$HOST" "$ROOT/frontend"

echo "==> 3/6 Mise a disposition des images ($TARGET)"
IMAGES=("${SERVICES[@]}" frontend)
case "$TARGET" in
  minikube) for i in "${IMAGES[@]}"; do minikube image load "foodexpress/$i:$TAG"; done
            minikube addons enable ingress >/dev/null; minikube addons enable metrics-server >/dev/null ;;
  kind)     for i in "${IMAGES[@]}"; do kind load docker-image "foodexpress/$i:$TAG"; done ;;
  registry) for i in "${IMAGES[@]}"; do docker tag "foodexpress/$i:$TAG" "$REGISTRY/$i:$TAG"; docker push "$REGISTRY/$i:$TAG"; done ;;
  *) echo "Cible inconnue : $TARGET"; exit 1 ;;
esac

echo "==> 4/6 Dapr et kube-prometheus-stack (Helm)"
helm repo add dapr https://dapr.github.io/helm-charts/ >/dev/null
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts >/dev/null
helm repo update >/dev/null
helm upgrade --install dapr dapr/dapr --version 1.14.4 -n dapr-system --create-namespace --wait
helm upgrade --install monitoring prometheus-community/kube-prometheus-stack -n monitoring --create-namespace \
  -f "$K8S/monitoring/values-kube-prometheus-stack.yaml" --wait

echo "==> 5/6 Application"
apply() { if [ "$TARGET" = registry ]; then sed "s#image: foodexpress/#image: ${REGISTRY}/#" "$@" | kubectl apply -f -; else kubectl apply -f "$@"; fi; }
kubectl apply -f "$K8S/manifests/00-namespace.yaml"
for f in "$K8S"/manifests/*.yaml; do apply "$f"; done
for d in user-service restaurant-service order-service delivery-service api-gateway frontend; do
  kubectl -n foodexpress rollout status deploy/$d --timeout=300s
done

echo "==> 6/6 Monitoring (ServiceMonitors, alertes, dashboard Grafana)"
kubectl apply -f "$K8S/monitoring/servicemonitors.yaml" -f "$K8S/monitoring/prometheusrule.yaml" -f "$K8S/monitoring/grafana-dashboard.yaml"

cat <<MSG

Termine.
  Application : http://$HOST   (ajouter la ligne "<IP> $HOST" dans /etc/hosts ; minikube : IP = \$(minikube ip), ou 127.0.0.1 avec 'minikube tunnel')
  Grafana     : kubectl -n monitoring port-forward svc/monitoring-grafana 3001:80   -> http://localhost:3001 (admin / valeur de grafana.adminPassword)
  Prometheus  : kubectl -n monitoring port-forward svc/monitoring-kube-prometheus-prometheus 9090
  Dashboard   : "FoodExpress - Charge et requetes"
MSG
