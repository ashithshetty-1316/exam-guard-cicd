terraform {
  required_providers {
    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 2.32"
    }
  }
}

provider "kubernetes" {
  config_path = var.kubeconfig_path
}

resource "kubernetes_namespace" "exam_guard" {
  metadata {
    name = var.namespace
    labels = {
      app        = "exam-guard-portal"
      managed-by = "terraform"
    }
  }
}