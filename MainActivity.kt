package com.veltix.praktikum6

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MainActivity : AppCompatActivity() {
    private lateinit var adapter: FilmAdapter
    private lateinit var progress: ProgressBar
    private lateinit var tvStatus: TextView
    private lateinit var btnLoad: Button
    private lateinit var btnNext: Button
    private val films = mutableListOf<Film>()
    private var request: Call<ApiResponse<FilmListData>>? = null

    private var offset = 0
    private var total = 0
    private var isLoading = false
    private var endReached = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        progress = findViewById(R.id.progress)
        tvStatus = findViewById(R.id.tvStatus)
        btnLoad = findViewById(R.id.btnLoad)
        btnNext = findViewById(R.id.btnNext)
        adapter = FilmAdapter(this, films)

        val listView = findViewById<ListView>(R.id.listFilm)
        listView.adapter = adapter
        listView.setOnItemClickListener { _, _, position, _ ->
            val intent = Intent(this, DetailActivity::class.java)
            intent.putExtra(DetailActivity.EXTRA_ID, films[position].id)
            startActivity(intent)
        }

        btnLoad.setOnClickListener { loadFilms(offset) }
        btnNext.setOnClickListener { loadFilms(offset + LIMIT) }

        loadFilms(0)
    }

    private fun loadFilms(targetOffset: Int) {
        request?.cancel()
        setLoading(true)
        tvStatus.text = "Memuat data film..."

        val apiCall = ApiClient.filmApi.getFilms(LIMIT, targetOffset)
        request = apiCall
        apiCall.enqueue(object : Callback<ApiResponse<FilmListData>> {
            override fun onResponse(
                call: Call<ApiResponse<FilmListData>?>,
                response: Response<ApiResponse<FilmListData>?>
            ) {
                val payLoad = response.body()?.data
                if (!response.isSuccessful || payLoad == null) {
                    setLoading(false)
                    tvStatus.text = "Gagal memuat daftar (kode ${response.code()})"
                    return
                }

                total = payLoad.total

                if (payLoad.items.isEmpty()) {
                    endReached = true
                    setLoading(false)
                    tvStatus.text = if (films.isEmpty()) "Belum ada film" else "Tidak ada data lagi"
                    return
                }

                endReached = false
                offset = targetOffset
                films.clear()
                films.addAll(payLoad.items)
                adapter.notifyDataSetChanged()

                val page = offset / LIMIT + 1
                val totalPages = (total + LIMIT - 1) / LIMIT
                tvStatus.text = "Halaman $page dari $totalPages | menampilkan ${films.size} dari $total film"
                setLoading(false)
            }

            override fun onFailure(call: Call<ApiResponse<FilmListData>?>, t: Throwable) {
                if (call.isCanceled) return
                setLoading(false)
                tvStatus.text = "Tidak dapat terhubung ke server"
                Log.e("Film", "Gagal memuat daftar", t)
            }
        })
    }
    private fun setLoading(loading: Boolean) {
        isLoading = loading
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        btnLoad.isEnabled = !loading
        btnNext.isEnabled = !loading && !endReached && offset + LIMIT < total
    }

    override fun onDestroy() {
        super.onDestroy()
        request?.cancel()
    }

    companion object {
        private const val LIMIT = 20
    }
}