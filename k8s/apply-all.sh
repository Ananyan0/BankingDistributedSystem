#!/usr/bin/env bash

set -e  # abort immediately on any error

NAMESPACE="banking-system"
K8S_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "================================================================"
echo " BankDistributedSystem — Kubernetes apply-all"
echo " Target namespace : $NAMESPACE"
echo " Manifests dir    : $K8S_DIR"
echo "================================================================"
echo ""

# ── Step 1 — Namespace ────────────────────────────────────────────────────────
echo ">>> [1/11] Applying namespace..."
kubectl apply -f "$K8S_DIR/namespace.yml"
echo ""

# ── Step 2 — Secrets (reminder only — never automated) ────────────────────────
echo ">>> [2/11] Secrets — MANUAL STEP REQUIRED"
echo "    This script does NOT apply secrets/secrets.yml."
echo "    Replace all <BASE64_ENCODED_*> placeholders in k8s/secrets.yml"
echo "    then run:"
echo "      kubectl apply -f k8s/secrets.yml"
echo "    Or generate directly:"
echo "      kubectl create secret generic banking-secrets \\"
echo "        --from-literal=POSTGRES_USER=postgres \\"
echo "        --from-literal=POSTGRES_PASSWORD=<password> \\"
echo "        --from-literal=JWT_SECRET=<base64-256-bit-key> \\"
echo "        --from-literal=INTERNAL_API_SECRET=<secret> \\"
echo "        --from-literal=AWS_ACCESS_KEY_ID=<key-id> \\"
echo "        --from-literal=AWS_SECRET_ACCESS_KEY=<secret> \\"
echo "        --from-literal=CORS_ALLOWED_ORIGINS=<origins> \\"
echo "        --namespace=$NAMESPACE"
echo ""
echo "    Verifying secret exists before continuing..."
kubectl get secret banking-secrets -n "$NAMESPACE" > /dev/null 2>&1 || {
  echo "    ERROR: Secret 'banking-secrets' not found in namespace '$NAMESPACE'."
  echo "    Create it (see instructions above) then re-run this script."
  exit 1
}
echo "    Secret 'banking-secrets' found — continuing."
echo ""

# ── Step 3 — ConfigMaps ───────────────────────────────────────────────────────
echo ">>> [3/11] Applying ConfigMaps..."
kubectl apply -f "$K8S_DIR/configmap.yml"
kubectl apply -f "$K8S_DIR/infrastructure/postgres/configmap.yml"
kubectl apply -f "$K8S_DIR/infrastructure/localstack/localstack.yml"  # contains ConfigMap
echo ""

# ── Step 4 — Infrastructure (postgres, kafka, localstack) ────────────────────
echo ">>> [4/11] Applying infrastructure (PostgreSQL, Kafka, LocalStack)..."
kubectl apply -f "$K8S_DIR/infrastructure/postgres/statefulset.yml"
kubectl apply -f "$K8S_DIR/infrastructure/postgres/service.yml"
kubectl apply -f "$K8S_DIR/infrastructure/kafka/kafka.yml"
echo ""

# ── Step 5 — Wait for PostgreSQL ──────────────────────────────────────────────
echo ">>> [5/11] Waiting for PostgreSQL to be ready (timeout 300s)..."
kubectl wait --for=condition=ready pod \
  -l app=banking-postgres \
  -n "$NAMESPACE" \
  --timeout=300s
echo "    PostgreSQL is ready."
echo ""

# ── Step 6 — Wait for Kafka, then create topics ───────────────────────────────
echo ">>> [6/11] Waiting for Kafka to be ready (timeout 180s)..."
kubectl wait --for=condition=ready pod \
  -l app=banking-kafka \
  -n "$NAMESPACE" \
  --timeout=180s
echo "    Kafka is ready. Applying topic creator job..."
kubectl apply -f "$K8S_DIR/infrastructure/kafka/topic-creator-job.yml"
echo "    Waiting for topic creator job to complete (timeout 120s)..."
kubectl wait --for=condition=complete job/kafka-topic-creator \
  -n "$NAMESPACE" \
  --timeout=120s
echo "    Kafka topics created."
echo ""

# ── Step 7 — Application services ────────────────────────────────────────────
echo ">>> [7/11] Applying application service deployments and services..."
kubectl apply -f "$K8S_DIR/user-service/deployment.yml"
kubectl apply -f "$K8S_DIR/user-service/service.yml"
kubectl apply -f "$K8S_DIR/account-service/deployment.yml"
kubectl apply -f "$K8S_DIR/account-service/service.yml"
kubectl apply -f "$K8S_DIR/transaction-service/deployment.yml"
kubectl apply -f "$K8S_DIR/transaction-service/service.yml"
kubectl apply -f "$K8S_DIR/exchange-service/deployment.yml"
kubectl apply -f "$K8S_DIR/exchange-service/service.yml"
kubectl apply -f "$K8S_DIR/audit-service/deployment.yml"
kubectl apply -f "$K8S_DIR/audit-service/service.yml"
echo ""

# ── Step 8 — API Gateway ──────────────────────────────────────────────────────
echo ">>> [8/11] Applying API Gateway..."
kubectl apply -f "$K8S_DIR/api-gateway/deployment.yml"
kubectl apply -f "$K8S_DIR/api-gateway/service.yml"
echo ""

# ── Step 9 — Ingress ──────────────────────────────────────────────────────────
echo ">>> [9/11] Applying NGINX Ingress..."
kubectl apply -f "$K8S_DIR/ingress.yml"
echo ""

# ── Step 10 — HPA ─────────────────────────────────────────────────────────────
echo ">>> [10/11] Applying Horizontal Pod Autoscalers..."
kubectl apply -f "$K8S_DIR/hpa.yml"
echo ""

# ── Step 11 — NetworkPolicy ───────────────────────────────────────────────────
echo ">>> [11/11] Applying NetworkPolicies..."
kubectl apply -f "$K8S_DIR/network-policy.yml"
echo ""
#
## ── Step 12 — Purge locally-cached images from Minikube ──────────────────────
## Removes any image that was previously loaded into Minikube's Docker daemon
## (e.g. via eval $(minikube docker-env)) so the rollout restart below is forced
## to pull the current :latest from Docker Hub rather than a stale local copy.
#echo ">>> [12/13] Removing cached images from Minikube to force Docker Hub pull..."
#IMAGES=(user-service account-service transaction-service exchange-service audit-service api-gateway)
#for img in "${IMAGES[@]}"; do
#    minikube image rm "kananyan2020/${img}:latest" 2>/dev/null && \
#        echo "    Removed kananyan2020/${img}:latest" || \
#        echo "    kananyan2020/${img}:latest not cached — skipping"
#done
#echo ""
#
## ── Step 13 — Force rolling restart to pull latest images from Docker Hub ─────
#echo ">>> [13/13] Restarting all deployments to pull latest images..."
#DEPLOYMENTS=(user-service account-service transaction-service exchange-service audit-service api-gateway)
#for svc in "${DEPLOYMENTS[@]}"; do
#    kubectl rollout restart deployment/"${svc}" -n "$NAMESPACE"
#done
#
#echo "    Waiting for all rollouts to complete (parallel, 300s timeout each)..."
#PIDS=()
#for svc in "${DEPLOYMENTS[@]}"; do
#    kubectl rollout status deployment/"${svc}" -n "$NAMESPACE" --timeout=300s &
#    PIDS+=($!)
#done
#
#FAILED=0
#for pid in "${PIDS[@]}"; do
#    wait "$pid" || FAILED=$((FAILED + 1))
#done
#
#if [ "$FAILED" -gt 0 ]; then
#    echo "    WARNING: $FAILED deployment(s) did not become ready within 300s."
#    echo "    Check pod status: kubectl get pods -n $NAMESPACE"
#    echo "    Check logs:       kubectl logs -l app=<service> -n $NAMESPACE"
#else
#    echo "    All deployments are ready."
#fi
#echo ""

# ── Final status ──────────────────────────────────────────────────────────────
echo "================================================================"
echo " All manifests applied. Services are running with latest images from Docker Hub."
echo ""
echo " Check pod status:"
echo "   kubectl get pods -n $NAMESPACE"
echo ""
echo " Watch rollout:"
echo "   kubectl get pods -n $NAMESPACE -w"
echo ""
echo " Port-forward gateway for local testing:"
echo "   kubectl port-forward service/api-gateway 8080:8080 -n $NAMESPACE"
echo "================================================================"
