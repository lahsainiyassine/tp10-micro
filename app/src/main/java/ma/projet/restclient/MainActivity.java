package ma.projet.restclient;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;
import ma.projet.restclient.adapter.CompteAdapter;
import ma.projet.restclient.entities.Compte;
import ma.projet.restclient.repository.CompteRepository;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements CompteAdapter.OnDeleteClickListener, CompteAdapter.OnUpdateClickListener {
    private RecyclerView recyclerView;
    private CompteAdapter adapter;
    private RadioGroup formatGroup;
    private FloatingActionButton fabAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initViews();
        setupRecyclerView();
        setupFormatSelection();
        setupAddButton();

        loadData("JSON");
    }

    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        formatGroup = findViewById(R.id.formatGroup);
        fabAdd = findViewById(R.id.fabAdd);
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CompteAdapter(this, this);
        recyclerView.setAdapter(adapter);
    }

    private void setupFormatSelection() {
        formatGroup.setOnCheckedChangeListener((group, checkedId) -> {
            String format = checkedId == R.id.radioJson ? "JSON" : "XML";
            loadData(format);
        });
    }

    private void setupAddButton() {
        fabAdd.setOnClickListener(v -> showAddCompteDialog());
    }

    private void showAddCompteDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_compte, null);

        TextInputEditText etSolde = dialogView.findViewById(R.id.etSolde);
        RadioGroup typeGroup = dialogView.findViewById(R.id.typeGroup);

        builder.setView(dialogView)
                .setTitle("Ajouter un compte")
                .setPositiveButton("Ajouter", (dialog, which) -> {
                    String soldeText = etSolde.getText() != null ? etSolde.getText().toString().trim() : "";
                    if (soldeText.isEmpty()) return;
                    double solde = Double.parseDouble(soldeText);
                    String type = typeGroup.getCheckedRadioButtonId() == R.id.radioCourant ? "COURANT" : "EPARGNE";
                    String formattedDate = getCurrentDateFormatted();
                    Compte compte = new Compte(null, solde, type, formattedDate);
                    addCompte(compte);
                })
                .setNegativeButton("Annuler", null)
                .create()
                .show();
    }

    private String getCurrentDateFormatted() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    private String getCurrentFormat() {
        return formatGroup.getCheckedRadioButtonId() == R.id.radioJson ? "JSON" : "XML";
    }

    private void addCompte(Compte compte) {
        CompteRepository compteRepository = new CompteRepository(getCurrentFormat());
        compteRepository.addCompte(compte, new Callback<Compte>() {
            @Override
            public void onResponse(Call<Compte> call, Response<Compte> response) {
                if (response.isSuccessful()) {
                    showToast("Compte ajouté");
                    loadData(getCurrentFormat());
                } else {
                    showToast("Erreur lors de l'ajout");
                }
            }

            @Override
            public void onFailure(Call<Compte> call, Throwable t) {
                showToast("Erreur réseau: " + t.getMessage());
            }
        });
    }

    private void loadData(String format) {
        CompteRepository compteRepository = new CompteRepository(format);
        compteRepository.getAllCompte(new Callback<List<Compte>>() {
            @Override
            public void onResponse(Call<List<Compte>> call, Response<List<Compte>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    runOnUiThread(() -> adapter.updateData(response.body()));
                }
            }

            @Override
            public void onFailure(Call<List<Compte>> call, Throwable t) {
                showToast("Erreur: " + t.getMessage());
            }
        });
    }

    @Override
    public void onUpdateClick(Compte compte) {
        showUpdateCompteDialog(compte);
    }

    private void showUpdateCompteDialog(Compte compte) {
        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_compte, null);

        TextInputEditText etSolde = dialogView.findViewById(R.id.etSolde);
        RadioGroup typeGroup = dialogView.findViewById(R.id.typeGroup);
        RadioButton radioCourant = dialogView.findViewById(R.id.radioCourant);
        RadioButton radioEpargne = dialogView.findViewById(R.id.radioEpargne);

        etSolde.setText(String.valueOf(compte.getSolde()));
        if ("COURANT".equalsIgnoreCase(compte.getType())) {
            radioCourant.setChecked(true);
        } else {
            radioEpargne.setChecked(true);
        }

        builder.setView(dialogView)
                .setTitle("Modifier un compte")
                .setPositiveButton("Modifier", (dialog, which) -> {
                    String soldeText = etSolde.getText() != null ? etSolde.getText().toString().trim() : "";
                    if (soldeText.isEmpty()) return;
                    compte.setSolde(Double.parseDouble(soldeText));
                    compte.setType(typeGroup.getCheckedRadioButtonId() == R.id.radioCourant ? "COURANT" : "EPARGNE");
                    updateCompte(compte);
                })
                .setNegativeButton("Annuler", null)
                .create()
                .show();
    }

    private void updateCompte(Compte compte) {
        CompteRepository compteRepository = new CompteRepository(getCurrentFormat());
        compteRepository.updateCompte(compte.getId(), compte, new Callback<Compte>() {
            @Override
            public void onResponse(Call<Compte> call, Response<Compte> response) {
                if (response.isSuccessful()) {
                    showToast("Compte modifié");
                    loadData(getCurrentFormat());
                } else {
                    showToast("Erreur lors de la modification");
                }
            }

            @Override
            public void onFailure(Call<Compte> call, Throwable t) {
                showToast("Erreur réseau: " + t.getMessage());
            }
        });
    }

    @Override
    public void onDeleteClick(Compte compte) {
        new AlertDialog.Builder(this)
                .setTitle("Confirmation")
                .setMessage("Voulez-vous vraiment supprimer ce compte ?")
                .setPositiveButton("Oui", (dialog, which) -> deleteCompte(compte))
                .setNegativeButton("Non", null)
                .show();
    }

    private void deleteCompte(Compte compte) {
        CompteRepository compteRepository = new CompteRepository(getCurrentFormat());
        compteRepository.deleteCompte(compte.getId(), new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    showToast("Compte supprimé");
                    loadData(getCurrentFormat());
                } else {
                    showToast("Erreur lors de la suppression");
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                showToast("Erreur réseau: " + t.getMessage());
            }
        });
    }

    private void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show());
    }
}
