/**
 * Module IAM & Sécurité Multi-Surfaces (schéma {@code iam_db} : users, user_sessions).
 * Zéro couplage SQL vers les autres schémas ; OTP & anti-bruteforce gérés dans Redis (TTL 5 min).
 */
package cm.nzountou.global.modules.iam;
