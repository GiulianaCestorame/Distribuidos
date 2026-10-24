import axios from 'axios'

const api = axios.create({
	baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8082/api',
})

api.interceptors.request.use((config) => {
	const token = localStorage.getItem('auth_token')

	if (token && !config.skipAuth) {
		config.headers.Authorization = `Bearer ${token}`
	}

	delete config.skipAuth
	return config
})

api.interceptors.response.use(
	(response) => response,
	(error) => {
		const responseData = error.response?.data
		const responseMessage =
			typeof responseData === 'string'
				? responseData
				: responseData?.message || responseData?.error

		if (responseMessage) {
			error.message = responseMessage
		} else if (!error.response) {
			error.message = 'No se pudo conectar con el servidor.'
		}

		return Promise.reject(error)
	}
)

export default api
