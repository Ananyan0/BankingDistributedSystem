#!/usr/bin/env bash

set -e  # abort immediately on any error

NAMESPACE="banking-system"
K8S_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "================================================================"
echo " BankDistributedSystem — Kubernetes delete-all"
echo " Target namespace : $NAMESPACE"
echo " Manifests dir    : $K8S_DIR"
echo "================================================================"
echo ""

# ── Step 1 — NetworkPolicies ───────────────────────────────────────
echo ">>> [1/11] Deleting NetworkPolicies..."
kubectl delete -f "$K8S_DIR/network-policy.yml" --ignore-not-found
echo ""

# ── Step 2 — HPA ───────────────────────────────────────────────────
echo ">>> [2/11] Deleting Horizontal Pod Autoscalers..."
kubectl delete -f "$K8S_DIR/hpa.yml" --ignore-not-found
echo ""

# ── Step 3 — Ingress ───────────────────────────────────────────────
echo ">>> [3/11] Deleting Ingress..."
kubectl delete -f "$K8S_DIR/ingress.yml" --ignore-not-found
echo ""

# ── Step 4 — API Gateway ───────────────────────────────────────────
echo ">>> [4/11] Deleting API Gateway..."
kubectl delete -f "$K8S_DIR/api-gateway/deployment.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/api-gateway/service.yml" --ignore-not-found
echo ""

# ── Step 5 — Application services ──────────────────────────────────
echo ">>> [5/11] Deleting application services..."
kubectl delete -f "$K8S_DIR/user-service/deployment.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/user-service/service.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/account-service/deployment.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/account-service/service.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/transaction-service/deployment.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/transaction-service/service.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/exchange-service/deployment.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/exchange-service/service.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/audit-service/deployment.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/audit-service/service.yml" --ignore-not-found
echo ""

# ── Step 6 — Kafka (topics + broker) ───────────────────────────────
echo ">>> [6/11] Deleting Kafka..."
kubectl delete -f "$K8S_DIR/infrastructure/kafka/topic-creator-job.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/infrastructure/kafka/kafka.yml" --ignore-not-found
echo ""

# ── Step 7 — PostgreSQL ────────────────────────────────────────────
echo ">>> [7/11] Deleting PostgreSQL..."
kubectl delete -f "$K8S_DIR/infrastructure/postgres/service.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/infrastructure/postgres/statefulset.yml" --ignore-not-found
echo ""

# ── Step 8 — LocalStack ────────────────────────────────────────────
echo ">>> [8/11] Deleting LocalStack..."
kubectl delete -f "$K8S_DIR/infrastructure/localstack/localstack.yml" --ignore-not-found
echo ""

# ── Step 9 — ConfigMaps ────────────────────────────────────────────
echo ">>> [9/11] Deleting ConfigMaps..."
kubectl delete -f "$K8S_DIR/configmap.yml" --ignore-not-found
kubectl delete -f "$K8S_DIR/infrastructure/postgres/configmap.yml" --ignore-not-found
echo ""

# ── Step 10 — Secrets (optional) ───────────────────────────────────
echo ">>> [10/11] Deleting Secrets (optional)..."
kubectl delete secret banking-secrets -n "$NAMESPACE" --ignore-not-found
echo ""

# ── Step 11 — Namespace ────────────────────────────────────────────
echo ">>> [11/11] Deleting namespace..."
kubectl delete -f "$K8S_DIR/namespace.yml" --ignore-not-found
echo ""

# ── Final status ───────────────────────────────────────────────────
echo "================================================================"
echo " All resources deletion triggered."
echo ""
echo " Check remaining resources:"
echo "   kubectl get all -n $NAMESPACE"
echo ""
echo " If namespace is stuck terminating:"
echo "   kubectl get namespace $NAMESPACE -w"
echo "================================================================"
