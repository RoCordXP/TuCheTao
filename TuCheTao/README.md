# TuCheTao

Plugin Minecraft **AutoCraft**: tu dong chuyen doi nguyen lieu tho thanh nguyen
lieu khac theo thoi gian thiet lap.

- **Java 21** · API **1.21.x -> 26.x**
- Chay tren **Spigot / Paper / Purpur / Folia** (1 jar duy nhat)
- Folia-native: RegionScheduler / AsyncScheduler qua SchedulerAdapter
- Du lieu luu trong plugins/TuCheTao/crafts/<ten>.yml

## Build

```bash
mvn clean package
# => target/TuCheTao-1.2.8.jar
```

## Lenh

| Lenh | Quyen | Mo ta |
| ---- | ----- | ----- |
| /createcraft <ten> | tuchetao.admin | Tao AutoCraft moi |
| /editcraft <ten>   | tuchetao.admin | Mo GUI chinh sua |
| /givecraft <ten>   | tuchetao.admin | Nhan vat pham AutoCraft (PDC) |
| /delcraft <ten>    | tuchetao.admin | Xoa AutoCraft |
| /autocraft         | moi nguoi      | Bat/tat che do AutoCraft |

## Su dung

1. /createcraft vang_ep -> tao AutoCraft moi.
2. /editcraft vang_ep -> dat icon, tao cong thuc, dat thoi gian.
3. /givecraft vang_ep  -> nhan vat pham AutoCraft.
4. /autocraft          -> bat che do, chuot phai vat pham de kich hoat.

## CAP NHAT BAN MOI (RAT QUAN TRONG)

Khi tai zip phien ban moi ve, TUYET DOI KHONG giai nen de len file cu.
Hay:

1. Xoa toan bo thu muc src/main/java/com/tuchetao cu.
2. Giai nen zip moi vao (PowerShell: Expand-Archive -Force).
3. mvn clean package lai.

Tron file cu + file moi se sinh loi "cannot find symbol" do cac class
cu thieu getter/constructor ma file moi can. Kiem tra nhanh nguyen ven bo ma:

```bash
node scripts/check-sources.mjs
# kiem tra getter TuCheTao, language key, ngoac {}, constructor arity
```
